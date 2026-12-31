package pe.carreraclara;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

public final class CardReader extends AccessibilityService {
    static boolean ready;
    private String lastWindowText = "", lastWindowApp = "";
    private Evaluator.Rules lastRules;
    private String parsedText, parsedApp;
    private Evaluator.Result parsedResult;
    @Override protected void onServiceConnected() { ready = true; }
    @Override public void onDestroy() { ready = false; OfferListener.stopWaiting(); super.onDestroy(); }
    @Override public void onInterrupt() { OfferListener.stopWaiting(); }

    private static final class Screen {
        final List<String> lines = new ArrayList<>();
        AccessibilityNodeInfo button;
        int actions, nodes;
        boolean incomplete;

        void visit(AccessibilityNodeInfo node, AccessibilityNodeInfo clickable, String pkg, int depth) {
            if (node == null || incomplete) return;
            if (++nodes > 600 || depth > 45) { incomplete = true; return; }
            if (!pkg.contentEquals(node.getPackageName() == null ? "" : node.getPackageName())
                    || node.isPassword() || node.isEditable()) return;
            if (node.isVisibleToUser() && node.isEnabled()) {
                if (node.isClickable()) clickable = node;
                CharSequence text = node.getText(), desc = node.getContentDescription();
                if (text == null || text.length() == 0) text = desc;
                if (text != null && text.length() > 0) {
                    String value = text.toString().trim();
                    lines.add(value);
                    if (NextOffer.acceptLabel(value) && clickable != null) {
                        if (clickable.equals(node) || (clickable.getChildCount() == 1
                                && node.equals(clickable.getChild(0)))) {
                            if (!clickable.equals(button)) { actions++; button = clickable; }
                        } else { incomplete = true; }
                    }
                }
            }
            for (int i = 0; i < node.getChildCount() && !incomplete; i++)
                visit(node.getChild(i), clickable, pkg, depth + 1);
        }
        String text() { return String.join("\n", lines); }
    }

    private Screen current(String pkg, int window) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getWindowId() != window || !pkg.contentEquals(
                root.getPackageName() == null ? "" : root.getPackageName())) return null;
        Screen screen = new Screen();
        screen.visit(root, null, pkg, 0);
        return screen.incomplete ? null : screen;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        long received = SystemClock.elapsedRealtimeNanos();
        String pkg = String.valueOf(event.getPackageName());
        String name = OfferListener.platform(pkg);
        if (!OfferListener.enabled(this, name) || getSystemService(KeyguardManager.class).isDeviceLocked()) return;
        long now = System.currentTimeMillis();
        long eventTime = now - (SystemClock.uptimeMillis() - event.getEventTime());
        if (event.getEventType() == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            // Ordinary notifications are handled by OfferListener; toast messages may carry a loss.
            if (event.getParcelableData() == null)
                OfferListener.outcome(this, name, "mensaje", String.join("\n", event.getText()), eventTime);
            return;
        }
        Screen card = current(pkg, event.getWindowId());
        if (card == null) return;
        String raw = card.text();
        boolean changed = !name.equals(lastWindowApp) || !raw.equals(lastWindowText);
        lastWindowApp = name;
        lastWindowText = raw;
        if ((changed && OfferListener.outcome(this, name, "pantalla", raw, eventTime)) || card.actions != 1) return;
        Evaluator.Rules rules = OfferListener.rules(this);
        if (rules != lastRules || !name.equals(parsedApp) || !raw.equals(parsedText)) {
            parsedResult = OfferCard.read(name, raw, rules);
            lastRules = rules;
            parsedApp = name;
            parsedText = raw;
        }
        Evaluator.Result result = parsedResult;
        if (OfferListener.armed() && result.state == Evaluator.State.MATCH)
            tryAccept(name, pkg, event, eventTime, raw, result, received);
        String status = name + " · Tarjeta en pantalla · " + result.text;
        if (!status.equals(OfferListener.prefs(this).getString("last", "")))
            OfferListener.prefs(this).edit().putString("last", status).putLong("lastTime", now).apply();
    }

    private void tryAccept(String name, String pkg, AccessibilityEvent event, long eventTime,
                           String raw, Evaluator.Result result, long received) {
        // Resolve the target again from the current window; a card can change during traversal.
        Screen fresh = current(pkg, event.getWindowId());
        if (fresh == null || fresh.actions != 1 || !fresh.text().equals(raw)) return;
        if (!OfferListener.next.claim(name, "screen", result.signature, eventTime, System.currentTimeMillis(), true, true)) return;
        long dispatchMicros = (SystemClock.elapsedRealtimeNanos() - received) / 1000;
        boolean sent = fresh.button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        OfferListener.prefs(this).edit().putLong("dispatchMicros", dispatchMicros).apply();
        OfferListener.recordAttempt(this, name + (sent ? " · Aceptación enviada desde la tarjeta."
                : " · El botón ya no está disponible. Comprueba el resultado."));
    }
}
