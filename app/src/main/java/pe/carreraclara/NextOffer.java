package pe.carreraclara;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** One live session shared by both platforms. Android calls it on the main thread. */
final class NextOffer {
    private final Set<String> alreadyVisible = new HashSet<>();
    private long armedAt = -1;

    void arm(long now, String[] visibleKeys) {
        alreadyVisible.clear();
        alreadyVisible.addAll(Arrays.asList(visibleKeys));
        armedAt = now;
    }
    boolean armed() { return armedAt >= 0; }
    void stop() { armedAt = -1; alreadyVisible.clear(); }
    void removed(String key) { alreadyVisible.remove(key); }

    boolean claim(String key, long postedAt, long now, boolean matches, boolean actionable) {
        if (!armed() || !matches || !actionable || alreadyVisible.contains(key)
                || postedAt <= armedAt || postedAt > now || now - postedAt > 15000) return false;
        stop();
        return true;
    }

    static boolean acceptLabel(String title) {
        if (title == null) return false;
        String label = Evaluator.clean(title);
        return label.equals("aceptar") || label.equals("aceptar viaje")
                || label.equals("aceptar solicitud") || label.equals("aceptar carrera");
    }
}
