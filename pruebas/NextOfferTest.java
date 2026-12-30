package pe.carreraclara;

public final class NextOfferTest {
    private static int checks;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        checks++;
    }
    public static void main(String[] args) {
        NextOffer session = new NextOffer();
        check(!session.claim("Uber", "uber", "uber", 101, 102, true, true), "Inicio manual");
        session.arm(100, new String[]{"visible"});
        check(!session.claim("Uber", "visible", "visible", 101, 102, true, true), "Actualización preexistente");
        check(!session.claim("Uber", "cabify", "cabify", 99, 102, true, true), "Anterior a activación");
        check(!session.claim("Uber", "cabify", "cabify", 110, 102, true, true), "Marca futura");
        check(!session.claim("Uber", "cabify", "cabify", 101, 15102, true, true), "Evento antiguo");
        check(!session.claim("Uber", "cabify", "cabify", 101, 102, false, true), "No cumple");
        check(!session.claim("Uber", "cabify", "cabify", 101, 102, true, false), "Sin acción utilizable");
        check(session.claim("Uber", "uber", "uber", 101, 102, true, true), "Primera coincidencia");
        check(!session.claim("Uber", "cabify", "cabify", 102, 103, true, true), "Oferta simultánea");
        check(!session.claim("Uber", "uber", "uber", 103, 104, true, true), "Repetición");
        check(session.outcome("Cabify", "pantalla", "Otro conductor aceptó el viaje", 105, 105) == null, "Otra plataforma");
        check(session.outcome("Uber", "pantalla", "Otro conductor aceptó el viaje", 99, 105) == null, "Mensaje anterior");
        check(session.outcome("Uber", "pantalla", "Algo salió mal", 105, 105) == null && session.pending(), "Ambiguo");
        check(session.outcome("Uber", "pantalla", "Otro conductor aceptó el viaje", 106, 106) != null && session.armed(), "Reanuda");
        check(!session.claim("Uber", "otra-clave", "uber", 108, 109, true, true), "No repite oferta perdida");
        check(session.claim("Uber", "nueva", "distinta", 110, 111, true, true), "Toma oferta nueva");
        check(session.outcome("Uber", "notificación", "Otro conductor aceptó el viaje", 115, 115) == null, "Pérdida duplicada");
        check(session.outcome("Uber", "pantalla", "Otro conductor aceptó el viaje", 116, 116) != null, "Segunda pérdida rápida");
        check(session.claim("Cabify", "nueva", "otra", 118, 119, true, true), "Otra plataforma después de perder");
        check(session.outcome("Cabify", "pantalla", "Viaje asignado", 120, 120) != null && !session.armed(), "Viaje confirmado");
        session.arm(200, new String[]{"visible"});
        session.removed("visible");
        check(session.claim("Uber", "visible", "visible", 201, 203, true, true), "Clave reutilizada tras retirada");
        session.arm(300, new String[]{});
        session.stop();
        check(!session.claim("Uber", "cabify", "cabify", 301, 302, true, true), "Modo desactivado");
        check(NextOffer.acceptLabel(" ACEPTAR VIAJE "), "Etiqueta explícita");
        check(!NextOffer.acceptLabel("No aceptar") && !NextOffer.acceptLabel("Ver oferta")
                && !NextOffer.acceptLabel("Aceptar términos") && !NextOffer.acceptLabel(null), "Otras acciones");
        System.out.println(checks + " pruebas de aceptación correctas");
    }
}
