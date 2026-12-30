package pe.carreraclara;

public final class EvaluatorTest {
    private static final String OFFER = "Oferta de viaje\nPago: S/ 24\nRecojo: 4 km\nViaje: 8 km\nOrigen: Lince\nDestino: San Isidro";
    private static final Evaluator.Rules BASE = new Evaluator.Rules("2,00", "", "");
    private static int count;
    static void check(String name, String text, Evaluator.Rules rules, Evaluator.State expected) {
        Evaluator.Result actual = Evaluator.evaluate(text, rules);
        if (actual.state != expected) throw new AssertionError(name + ": " + actual.text);
        count++;
    }
    public static void main(String[] args) {
        check("Igual al mínimo", OFFER, BASE, Evaluator.State.MATCH);
        check("Incluye recojo", OFFER.replace("24","18"), BASE, Evaluator.State.BELOW);
        check("Sin redondear para decidir", OFFER.replace("24","23,99"), BASE, Evaluator.State.BELOW);
        check("Recojo ausente", OFFER.replace("Recojo: 4 km",""), BASE, Evaluator.State.INCOMPLETE);
        check("Pago ausente", OFFER.replace("S/ 24",""), BASE, Evaluator.State.INCOMPLETE);
        check("Pago ambiguo", OFFER + "\nS/ 8", BASE, Evaluator.State.INCOMPLETE);
        check("Dos distancias", OFFER.replace("4 km","4 km o 7 km"), BASE, Evaluator.State.INCOMPLETE);
        check("Dos recojos", OFFER + "\nRecojo: 3 km", BASE, Evaluator.State.INCOMPLETE);
        check("Distritos", OFFER, new Evaluator.Rules("2","lincé","SAN ISIDRO"), Evaluator.State.MATCH);
        check("Otro origen", OFFER, new Evaluator.Rules("2","Surco",""), Evaluator.State.BELOW);
        check("Destino ausente", OFFER.replace("Destino:", "Zona:"), new Evaluator.Rules("2","","Surco"), Evaluator.State.INCOMPLETE);
        check("Parte de una palabra", OFFER, new Evaluator.Rules("2","Linc",""), Evaluator.State.BELOW);
        check("Viaje completado", OFFER+"\nViaje completado", BASE, Evaluator.State.IGNORE);
        check("Aviso genérico", "Estás conectado", BASE, Evaluator.State.IGNORE);
        check("Aviso genérico de viaje", "Nueva solicitud de viaje", BASE, Evaluator.State.INCOMPLETE);
        check("Decimales", OFFER.replace("4 km","4,5 km").replace("8 km","7.5 km"), BASE, Evaluator.State.MATCH);
        check("Recogida inmediata", OFFER.replace("4 km","0 km"), BASE, Evaluator.State.MATCH);
        check("Viaje nulo", OFFER.replace("8 km","0 km"), BASE, Evaluator.State.INCOMPLETE);
        check("Líneas repetidas", OFFER+"\nPago: S/ 24", BASE, Evaluator.State.MATCH);
        check("Formato con sufijo", OFFER.replace("Recojo: 4 km","4 km hasta el pasajero").replace("Viaje: 8 km","8 km de viaje"), BASE, Evaluator.State.MATCH);
        check("Rango de tarifas", OFFER.replace("S/ 24","S/ 24 - 26"), BASE, Evaluator.State.INCOMPLETE);
        check("Oferta con bono", OFFER+"\nBono: S/ 8", BASE, Evaluator.State.IGNORE);
        System.out.println(count + " pruebas correctas");
    }
}
