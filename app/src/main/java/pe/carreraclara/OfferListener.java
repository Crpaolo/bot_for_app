package pe.carreraclara;

import android.Manifest;
import android.app.Notification;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashSet;
import java.util.Set;

public final class OfferListener extends NotificationListenerService {
    static final String CHANNEL = "ofertas";
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("reglas", MODE_PRIVATE); }
    private static String cachedMin, cachedFrom, cachedTo;
    private static Evaluator.Rules cachedRules;
    static Evaluator.Rules rules(Context c) {
        SharedPreferences p = prefs(c);
        String min = p.getString("min", "2.00"), from = p.getString("from", ""), to = p.getString("to", "");
        if (!min.equals(cachedMin) || !from.equals(cachedFrom) || !to.equals(cachedTo)) {
            cachedRules = new Evaluator.Rules(min, from, to);
            cachedMin = min; cachedFrom = from; cachedTo = to;
        }
        return cachedRules;
    }
    static String platform(String pkg) {
        if ("com.ubercab.driver".equals(pkg)) return "Uber";
        if ("com.cabify.driver".equals(pkg)) return "Cabify";
        return null;
    }
    static void channel(Context c) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Carreras que cumplen", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Avisos de ofertas que cumplen tus filtros");
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    private static OfferListener connected;
    static final NextOffer next = new NextOffer();

    @Override public void onListenerConnected() { connected = this; }
    @Override public void onListenerDisconnected() {
        disconnect();
        super.onListenerDisconnected();
    }
    @Override public void onDestroy() {
        disconnect();
        super.onDestroy();
    }
    private void disconnect() {
        if (connected == this) { connected = null; next.stop(); }
    }
    static boolean armed() { return next.armed(); }
    static void stopWaiting() { next.stop(); }
    static boolean enabled(Context c, String name) {
        SharedPreferences p = prefs(c);
        String scope = p.getString("scope", "Ambas");
        return name != null && p.getBoolean("active", false) && (scope.equals("Ambas") || scope.equals(name));
    }
    static boolean waitForNext(Context c) {
        if (!prefs(c).getBoolean("active", false) || (connected == null && !CardReader.ready)) return false;
        try {
            Set<String> keys = new LinkedHashSet<>();
            if (connected != null) {
                StatusBarNotification[] visible = connected.getActiveNotifications();
                if (visible == null) return false;
                for (StatusBarNotification n : visible)
                    if (platform(n.getPackageName()) != null) keys.add(n.getKey());
            }
            next.arm(System.currentTimeMillis(), keys.toArray(new String[0]));
            return true;
        } catch (SecurityException e) { return false; }
    }
    static void recordAttempt(Context c, String message) {
        prefs(c).edit().putString("lastAttempt", message).putLong("attemptTime", System.currentTimeMillis()).apply();
    }
    static boolean outcome(Context c, String name, String source, String text, long event) {
        String transition = next.outcome(name, source, text, event, System.currentTimeMillis());
        if (transition == null) return false;
        recordAttempt(c, name + " · " + transition);
        return true;
    }

    private static PendingIntent acceptAction(StatusBarNotification sbn) {
        Notification.Action[] actions = sbn.getNotification().actions;
        PendingIntent chosen = null;
        if (actions == null) return null;
        for (Notification.Action a : actions) {
            if (a == null || a.title == null || !NextOffer.acceptLabel(a.title.toString())) continue;
            if (chosen != null || a.actionIntent == null || a.getRemoteInputs() != null
                    || !sbn.getPackageName().equals(a.actionIntent.getCreatorPackage())
                    || (Build.VERSION.SDK_INT >= 31 && a.isAuthenticationRequired())) return null;
            chosen = a.actionIntent;
        }
        return chosen;
    }

    private static String offerText(Notification n) {
        Bundle e = n.extras;
        if (e == null) return "";
        Set<String> lines = new LinkedHashSet<>();
        for (String key : new String[]{Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT}) {
            CharSequence v = e.getCharSequence(key);
            if (v != null) lines.add(v.toString());
        }
        CharSequence[] more = e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if (more != null) for (CharSequence v : more) if (v != null) lines.add(v.toString());
        return String.join("\n", lines);
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        long received = android.os.SystemClock.elapsedRealtimeNanos();
        String name = platform(sbn.getPackageName());
        if (!enabled(this, name)) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        String body = offerText(n);
        if (outcome(this, name, "notificación", body, sbn.getPostTime())) return;
        Evaluator.Result result = Evaluator.evaluate(body, rules(this));
        String status = result.state == Evaluator.State.IGNORE ? "Aviso sin oferta reconocible." : result.text;
        PendingIntent action = acceptAction(sbn);
        String buttonInfo = action == null ? "Sin acción compatible de aceptación." : "Acción Aceptar disponible.";
        String attempt = null;
        long dispatchMicros = -1;
        if (next.claim(name, sbn.getKey(), result.signature, sbn.getPostTime(), System.currentTimeMillis(),
                result.state == Evaluator.State.MATCH,
                action != null && !getSystemService(KeyguardManager.class).isDeviceLocked())) {
            try {
                dispatchMicros = (android.os.SystemClock.elapsedRealtimeNanos() - received) / 1000;
                action.send();
                attempt = "Aceptación enviada. Verifica la asignación en " + name + ".";
            } catch (PendingIntent.CanceledException | SecurityException e) {
                attempt = "La acción ya no está disponible. Revisa " + name + ".";
            }
        }
        SharedPreferences.Editor update = prefs(this).edit().putString("last", name + " · " + status + "\n" + buttonInfo)
                .putLong("lastTime", System.currentTimeMillis());
        if (attempt != null) update.putLong("dispatchMicros", dispatchMicros).putString("lastAttempt", attempt).putLong("attemptTime", System.currentTimeMillis());
        update.apply();
        if (result.state != Evaluator.State.MATCH) {
            nm.cancel(sbn.getKey(), 1);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        channel(this);
        Notification card = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_road).setContentTitle(attempt == null ? name + " · Cumple tus filtros" : name + " · Respuesta automática")
                .setContentText(attempt == null ? result.text : attempt)
                .setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setTimeoutAfter(20000).build();
        nm.notify(sbn.getKey(), 1, card);
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        if (platform(sbn.getPackageName()) != null) {
            next.removed(sbn.getKey());
            getSystemService(NotificationManager.class).cancel(sbn.getKey(), 1);
        }
    }
}
