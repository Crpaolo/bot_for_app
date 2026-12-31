package pe.carreraclara;

import java.util.Arrays;
import java.util.Locale;

/** Synthetic, single-threaded JVM measurement. Android delivery and IPC are outside this interval. */
public final class OfferBenchmark {
    private static final String CARD = "Aceptar\nExtra Comfort\nS/. 28.95 para ti\n+ S/. 13.20 de peajes\n4 min · 592 m\nCallao - Avenida Pacasmayo\n43 min · 25.6 km\nLurigancho - Avenida Huachipa";
    private static final String UBER = "Comfort\nS/ 25.50\n8 min (2.2 km)\nCentro - avenida Lima\n15 min (5.4 km)\nSurco - avenida Central\nAceptar viaje";
    private static final String NOTICE = "Oferta de viaje\nPago: S/ 24\nRecojo: 4 km\nViaje: 8 km\nOrigen: Lince\nDestino: San Isidro";
    private static final String[] INPUTS = {CARD, UBER, NOTICE};
    private static final Evaluator.Rules[] RULES = {
        new Evaluator.Rules("1", "Callao", "Lurigancho"),
        new Evaluator.Rules("2", "", "Surco"),
        new Evaluator.Rules("2", "Lince", "San Isidro")
    };
    public static void main(String[] args) {
        NextOffer session = new NextOffer();
        String[] empty = new String[0];
        long[] times = new long[30000];
        for (int i = 0; i < 45000; i++) {
            int k = i % INPUTS.length;
            String app = k == 0 ? "Cabify" : "Uber";
            String source = k == 2 ? "notificación" : "pantalla";
            session.arm(100, empty);
            long start = System.nanoTime();
            session.outcome(app, source, INPUTS[k], 101, 102);
            Evaluator.Result r = k == 2 ? Evaluator.evaluate(INPUTS[k], RULES[k])
                    : OfferCard.read(app, INPUTS[k], RULES[k]);
            boolean ok = session.claim(app, source, r.signature, 101, 102, r.state == Evaluator.State.MATCH, true);
            long elapsed = System.nanoTime() - start;
            if (!ok) throw new AssertionError("Oferta de referencia " + k);
            if (i >= 15000) times[i - 15000] = elapsed;
        }
        Arrays.sort(times);
        System.out.printf(Locale.ROOT, "n=%d p50=%.3f ms p95=%.3f ms%n", times.length,
                times[14999] / 1e6, times[28499] / 1e6);
    }
}
