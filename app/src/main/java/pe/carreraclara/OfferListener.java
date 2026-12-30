package pe.carreraclara;

import android.Manifest;
import android.app.Notification;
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
    static Evaluator.Rules rules(Context c) {
        SharedPreferences p = prefs(c);
        return new Evaluator.Rules(p.getString("min", "2.00"), p.getString("from", ""), p.getString("to", ""));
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
        String name = platform(sbn.getPackageName());
        if (name == null || !prefs(this).getBoolean("active", false)) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Evaluator.Result result = Evaluator.evaluate(offerText(n), rules(this));
        String status = result.state == Evaluator.State.IGNORE ? "Aviso sin oferta reconocible." : result.text;
        prefs(this).edit().putString("last", name + " · " + status)
                .putLong("lastTime", System.currentTimeMillis()).apply();
        if (result.state != Evaluator.State.MATCH) {
            nm.cancel(sbn.getKey(), 1);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        channel(this);
        Notification card = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_road).setContentTitle(name + " · Cumple tus filtros")
                .setContentText(result.text.substring(result.text.indexOf("·") + 1).trim())
                .setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setTimeoutAfter(20000).build();
        nm.notify(sbn.getKey(), 1, card);
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        if (platform(sbn.getPackageName()) != null)
            getSystemService(NotificationManager.class).cancel(sbn.getKey(), 1);
    }
}
