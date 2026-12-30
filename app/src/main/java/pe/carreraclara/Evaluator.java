package pe.carreraclara;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Evaluates self-contained offers. Never combine fields from different notifications. */
final class Evaluator {
    private static final String NUMBER = "([0-9]{1,4}(?:[.,][0-9]{1,2})?)";
    private static final Pattern MONEY = Pattern.compile("(?<![a-z])s/\\.?\\s*" + NUMBER + "(?![0-9.,])");
    private static final Pattern CURRENCY = Pattern.compile("(?<![a-z])s/");
    private static final Pattern KM = Pattern.compile("(?<![-+.,0-9])" + "([0-9]{1,4}(?:[.,][0-9]{1,3})?)" + "\\s*km\\b");
    private static final String PICKUP = "(?:recojo|recogida|hasta el pasajero|hasta el punto de partida)";
    private static final String TRIP = "(?:viaje|trayecto|recorrido|con pasajero)";
    private static final Pattern PICK_LINE = label(PICKUP);
    private static final Pattern TRIP_LINE = label(TRIP);
    private static final Pattern OTHER = Pattern.compile("\\b(bono|promocion|incentivo|propina|comision|historial|resumen|finalizado|completado|cancelado|tarifa dinamica)\\b");
    private static final Pattern OFFER = Pattern.compile("\\b(viaje|oferta|solicitud|carrera|trayecto)\\b");

    static final class Rules {
        final BigDecimal minimum;
        final String origin, destination;
        Rules(String minimum, String origin, String destination) {
            String value = minimum.trim().replace(',', '.');
            if (!value.matches("[0-9]{1,3}(\\.[0-9]{1,2})?") || new BigDecimal(value).signum() <= 0)
                throw new IllegalArgumentException("Ingresa un mínimo mayor que cero, con hasta dos decimales.");
            this.minimum = new BigDecimal(value);
            this.origin = origin;
            this.destination = destination;
        }
    }

    enum State { MATCH, BELOW, INCOMPLETE, IGNORE }

    static final class Result {
        final State state;
        final String text;
        final String signature;
        Result(State state, String text) { this(state, text, ""); }
        Result(State state, String text, String signature) {
            this.state = state; this.text = text; this.signature = signature;
        }
    }

    private static Pattern label(String words) {
        return Pattern.compile("^(?:" + words + "\\s*(?::|\\s)|.*\\b(?:de |de distancia )?" + words + "\\s*$)");
    }

    static String clean(String s) {
        String simple = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return simple.toLowerCase(Locale.ROOT).replace('\u00a0', ' ').trim();
    }

    private static BigDecimal decimal(String s) { return new BigDecimal(s.replace(',', '.')); }

    private static final class Field {
        String value;
        boolean conflict;
        void add(String item) {
            if (value != null && !value.equals(item)) conflict = true;
            value = item;
        }
        boolean missing() { return value == null || conflict; }
    }

    private static boolean zoneMatches(String area, String wanted) {
        String name = clean(wanted);
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(name) + "(?![a-z0-9])").matcher(area).find();
    }

    static Result evaluate(String raw, Rules rules) {
        String input = clean(raw);
        if (!OFFER.matcher(input).find() || OTHER.matcher(input).find())
            return new Result(State.IGNORE, "Texto sin una oferta reconocible.");
        Field pay = new Field(), pickup = new Field(), trip = new Field();
        Field origin = new Field(), destination = new Field();
        Set<String> lines = new LinkedHashSet<>();
        for (String line : input.split("[\\r\\n|•]+")) lines.add(line.trim());
        int amounts = 0;
        for (String line : lines) {
            Matcher currency = CURRENCY.matcher(line);
            while (currency.find()) amounts++;
            Matcher price = MONEY.matcher(line);
            if (price.find() && line.substring(price.end()).trim().isEmpty()
                    && line.substring(0, price.start()).trim().matches("(?:pago|oferta|tarifa|ganancia|viaje)?\\s*:?"))
                pay.add(price.group(1));
            if (line.startsWith("origen:")) origin.add(line.substring(7).trim());
            if (line.startsWith("destino:")) destination.add(line.substring(8).trim());
            Matcher distance = KM.matcher(line);
            if (!distance.find()) continue;
            String value = distance.group(1);
            boolean isPickup = PICK_LINE.matcher(line).find();
            boolean isTrip = TRIP_LINE.matcher(line).find();
            if (distance.find() || (isPickup && isTrip)) {
                return new Result(State.INCOMPLETE, "Distancias ambiguas.");
            }
            if (isPickup) pickup.add(value);
            if (isTrip) trip.add(value);
        }
        if (amounts != 1 || pay.missing() || pickup.missing() || trip.missing())
            return new Result(State.INCOMPLETE, "Se necesita un pago único en soles y los km de recojo y de viaje identificados.");
        BigDecimal total = decimal(pickup.value).add(decimal(trip.value));
        if (decimal(trip.value).signum() <= 0 || decimal(pay.value).signum() <= 0)
            return new Result(State.INCOMPLETE, "Revisa el monto y la distancia del viaje.");
        BigDecimal amount = decimal(pay.value);
        String rate = amount.divide(total, 2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
        String detail = "S/ " + rate + "/km · " + total.stripTrailingZeros().toPlainString().replace('.', ',') + " km con recojo";
        if (amount.compareTo(rules.minimum.multiply(total)) < 0)
            return new Result(State.BELOW, "Debajo del mínimo · " + detail);
        Field[] zones = {origin, destination};
        String[] wanted = {rules.origin, rules.destination};
        String[] names = {"origen", "destino"};
        for (int i = 0; i < zones.length; i++) {
            if (wanted[i].trim().isEmpty()) continue;
            if (zones[i].missing() || zones[i].value.isEmpty())
                return new Result(State.INCOMPLETE, "Falta verificar la zona de " + names[i] + " · " + detail);
            if (!zoneMatches(zones[i].value, wanted[i]))
                return new Result(State.BELOW, "Fuera de la zona de " + names[i] + " · " + detail);
        }
        return new Result(State.MATCH, "Cumple tus filtros · " + detail, amount.stripTrailingZeros()
                + "/" + decimal(pickup.value).stripTrailingZeros() + "/" + decimal(trip.value).stripTrailingZeros());
    }
}
