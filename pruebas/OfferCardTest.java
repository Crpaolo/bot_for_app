package pe.carreraclara;

public final class OfferCardTest {
    static int checks;
    static void check(boolean ok) {
        if (!ok) throw new AssertionError("Falla en tarjeta " + (checks + 1));
        checks++;
    }
    public static void main(String[] args) {
        Evaluator.Rules base = new Evaluator.Rules("1.50","","");
        String cab = "PEN 15.70\nAceptar\nExtra Comfort\nS/. 28.95 para ti\n+ S/. 13.20 de peajes\n4 min · 592 m\nCallao - Avenida Pacasmayo\nPeajes\n43 min · 25.6 km\nLurigancho - Avenida Huachipa";
        Evaluator.Result r = OfferCard.read("Cabify", cab, base);
        check(r.state == Evaluator.State.BELOW && r.text.contains("1,11/km") && r.text.contains("26,192 km"));
        check(OfferCard.read("Cabify",cab,new Evaluator.Rules("1","callao","lurigancho")).state == Evaluator.State.MATCH);
        check(OfferCard.read("Cabify",cab,new Evaluator.Rules("1","callao","surco")).state == Evaluator.State.BELOW);
        check(OfferCard.read("Cabify",cab.replace("S/. 28.95 para ti","S/.\n28.95\npara ti"),base).state == Evaluator.State.BELOW);
        String uber = "Comfort\nCOP16,573\n8 min (2.2 km)\n15 min (5.4 km)\nAceptar contrato de renta";
        check(OfferCard.read("Uber",uber,base).state == Evaluator.State.INCOMPLETE);
        String peru = uber.replace("COP16,573","S/ 16,57");
        check(OfferCard.read("Uber",peru,base).state == Evaluator.State.MATCH);
        check(OfferCard.read("Uber",peru.replace("15 min (5.4 km)",""),base).state == Evaluator.State.INCOMPLETE);
        check(OfferCard.read("Uber",peru+"\nS/ 41",base).state == Evaluator.State.INCOMPLETE);
        check(OfferCard.read("Cabify",cab+"\n5 min · 8 km",base).state == Evaluator.State.INCOMPLETE);
        System.out.println(checks + " pruebas de tarjetas correctas");
    }
}
