package pe.carreraclara;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Both Android services deliver events on the main thread in the same process. */
final class NextOffer {
    private static final Pattern BREAK = Pattern.compile("[\\r\\n]+");
    private static final Pattern ASSIGNED = Pattern.compile("viaje (asignado|confirmado)|recoge al (pasajero|usuario)|dirigete al punto de (recogida|recojo)");
    private static final Pattern LOST = Pattern.compile("otro (conductor|socio conductor) (ya )?(acepto|tomo) (este |el |la )?(viaje|oferta|solicitud|servicio)|(?:el |este |esta )?(?:viaje|oferta|solicitud|servicio) (?:fue |ha sido )(?:asignado|asignada) a otro conductor");
    private final Set<String> alreadyVisible = new HashSet<>();
    private final Set<String> attempted = new HashSet<>();
    private long armedAt = -1, sentAt;
    private String pendingApp;
    private long lastLossAt = -1;
    private String lastLossSource;

    void arm(long now, String[] visibleKeys) {
        stop();
        alreadyVisible.addAll(Arrays.asList(visibleKeys));
        armedAt = now;
    }
    boolean armed() { return armedAt >= 0 && pendingApp == null; }
    boolean pending() { return pendingApp != null; }
    void stop() {
        armedAt = -1;
        pendingApp = null;
        lastLossAt = -1;
        alreadyVisible.clear();
        attempted.clear();
    }
    void removed(String key) { alreadyVisible.remove(key); }

    boolean claim(String app, String key, String signature, long postedAt, long now, boolean matches, boolean actionable) {
        if (!armed() || !matches || !actionable || signature.isEmpty() || alreadyVisible.contains(key)
                || postedAt <= armedAt || postedAt > now || now - postedAt > 15000
                || !attempted.add(app + "/" + signature)) return false;
        pendingApp = app;
        sentAt = now;
        return true;
    }

    String outcome(String app, String source, String message, long eventTime, long now) {
        if (armedAt < 0 || eventTime < armedAt || eventTime > now || now - eventTime > 5000)
            return null;
        boolean assigned = false, lost = false;
        for (String line : BREAK.split(Evaluator.clean(message))) {
            String phrase = line.trim();
            if (phrase.endsWith(".") || phrase.endsWith("!")) phrase = phrase.substring(0, phrase.length() - 1);
            assigned |= ASSIGNED.matcher(phrase).matches();
            lost |= LOST.matcher(phrase).matches();
        }
        if (assigned && (armed() || (app.equals(pendingApp) && eventTime >= sentAt))) {
            stop();
            return "Viaje asignado. Búsqueda en pausa.";
        }
        // Late messages and repeated copies of the preceding loss cannot open a new attempt.
        if (!lost || !app.equals(pendingApp) || eventTime < sentAt || now - sentAt > 60000) return null;
        if (lastLossAt >= 0 && !source.equals(lastLossSource) && now - lastLossAt < 5000) return null;
        pendingApp = null;
        armedAt = now;
        lastLossAt = now;
        lastLossSource = source;
        return "Otro conductor tomó la oferta. Buscando la siguiente.";
    }

    static boolean acceptLabel(String title) {
        if (title == null) return false;
        String label = Evaluator.clean(title);
        return label.equals("aceptar") || label.equals("aceptar viaje") || label.equals("aceptar solicitud")
                || label.equals("aceptar carrera") || label.equals("aceptar contrato de renta");
    }
}
