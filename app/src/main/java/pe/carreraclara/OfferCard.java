package pe.carreraclara;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Input is visible text from a single driver window, in accessibility traversal order. */
final class OfferCard {
    private static final String SOLES = "(?:s/\\.?|pen)\\s*([0-9]{1,4}(?:[.,][0-9]{1,2})?)";
    private static final Pattern CAB_FARE = Pattern.compile("(?m)^\\s*" + SOLES + "\\s+para ti[ \\t]*$");
    private static final Pattern UBER_FARE = Pattern.compile("(?m)^\\s*" + SOLES + "[ \\t]*$");
    private static final Pattern LEG = Pattern.compile("(?m)^\\s*\\d{1,3}\\s*min(?:utos?)?\\s*(?:[·•(]\\s*)?([0-9]{1,4}(?:[.,][0-9]{1,3})?)\\s*(km|m)\\s*\\)?[ \\t]*$");

    static Evaluator.Result read(String app, String raw, Evaluator.Rules rules) {
        String text = Evaluator.clean(raw);
        if (Pattern.compile("(?i)\\b(?:cop|usd|col\\$)\\s*\\d|\\b(?:cop|usd)\\b").matcher(text).find())
            return missing("La tarjeta usa otra moneda. Los filtros están en soles.");
        Matcher fare = (app.equals("Cabify") ? CAB_FARE : UBER_FARE).matcher(text);
        if (!fare.find()) return missing("Falta el pago identificable en soles.");
        String pay = fare.group(1);
        if (fare.find()) return missing("Hay más de un pago posible.");
        Matcher leg = LEG.matcher(text);
        List<String> distances = new ArrayList<>(), places = new ArrayList<>();
        while (leg.find()) {
            BigDecimal distance = new BigDecimal(leg.group(1).replace(',', '.'));
            if (leg.group(2).equals("m")) distance = distance.movePointLeft(3);
            distances.add(distance.stripTrailingZeros().toPlainString());
            String tail = text.substring(leg.end()).trim();
            String line = tail.isEmpty() ? "" : tail.split("\\n", 2)[0].trim();
            // Only treat an address-like line directly after a leg as a zone.
            places.add(line.matches(".*[a-z].*") && (line.contains(" - ") || line.contains(","))
                    && !line.contains("s/") ? line : "");
        }
        if (distances.size() != 2) return missing("Se necesitan dos tramos claros: recojo y viaje.");
        return Evaluator.evaluate("Oferta de viaje\nPago: S/ " + pay + "\nRecojo: " + distances.get(0)
                + " km\nViaje: " + distances.get(1) + " km\nOrigen: " + places.get(0)
                + "\nDestino: " + places.get(1), rules);
    }

    private static Evaluator.Result missing(String why) {
        return new Evaluator.Result(Evaluator.State.INCOMPLETE, why);
    }
}
