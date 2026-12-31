package pe.carreraclara;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Input is visible text from a single driver window, in accessibility traversal order. */
final class OfferCard {
    private static final String SOLES = "(?:s/\\.?|pen)\\s*([0-9]{1,4}(?:[.,][0-9]{1,2})?)";
    private static final Pattern CAB_FARE = Pattern.compile("(?m)^\\s*" + SOLES + "\\s+para ti[ \\t]*$");
    private static final Pattern UBER_FARE = Pattern.compile("(?m)^\\s*" + SOLES + "[ \\t]*$");
    private static final Pattern LEG = Pattern.compile("(?m)^\\s*\\d{1,3}\\s*min(?:utos?)?\\s*(?:[·•(]\\s*)?([0-9]{1,4}(?:[.,][0-9]{1,3})?)\\s*(km|m)\\s*\\)?[ \\t]*$");

    private static final Pattern FOREIGN = Pattern.compile("(?i)\\b(?:cop|usd|col\\$)\\s*\\d|\\b(?:cop|usd)\\b");
    private static final Pattern ADDRESS = Pattern.compile(".*[a-z].*");

    static Evaluator.Result read(String app, String raw, Evaluator.Rules rules) {
        String text = Evaluator.clean(raw);
        if (FOREIGN.matcher(text).find())
            return missing("La tarjeta usa otra moneda. Los filtros están en soles.");
        Matcher fare = (app.equals("Cabify") ? CAB_FARE : UBER_FARE).matcher(text);
        if (!fare.find()) return missing("Falta el pago identificable en soles.");
        String pay = fare.group(1);
        if (fare.find()) return missing("Hay más de un pago posible.");
        Matcher leg = LEG.matcher(text);
        BigDecimal[] distance = new BigDecimal[2];
        String[] place = new String[2];
        for (int i = 0; i < 2; i++) {
            if (!leg.find()) return missing("Se necesitan dos tramos claros: recojo y viaje.");
            BigDecimal number = new BigDecimal(leg.group(1).replace(',', '.'));
            distance[i] = leg.group(2).equals("m") ? number.movePointLeft(3) : number;
            // A third fractional digit in km is supported; finer precision is ambiguous.
            if (distance[i].stripTrailingZeros().scale() > 3) return missing("Distancia imprecisa.");
            String tail = text.substring(leg.end()).trim();
            int end = tail.indexOf('\n');
            String line = (end < 0 ? tail : tail.substring(0, end)).trim();
            place[i] = (line.contains(" - ") || line.contains(",")) && !line.contains("s/") &&
                    ADDRESS.matcher(line).matches() ? line : "";
        }
        if (leg.find()) return missing("Se necesitan dos tramos claros: recojo y viaje.");
        return Evaluator.compare(new BigDecimal(pay.replace(',', '.')), distance[0], distance[1],
                place[0], place[1], rules);
    }

    private static Evaluator.Result missing(String why) {
        return new Evaluator.Result(Evaluator.State.INCOMPLETE, why);
    }
}
