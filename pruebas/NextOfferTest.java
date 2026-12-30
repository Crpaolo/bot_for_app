package pe.carreraclara;

public final class NextOfferTest {
    private static int checks;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        checks++;
    }
    public static void main(String[] args) {
        NextOffer session = new NextOffer();
        check(!session.claim("uber", 101, 102, true, true), "Inicio manual");
        session.arm(100, new String[]{"visible"});
        check(!session.claim("visible", 101, 102, true, true), "Actualización preexistente");
        check(!session.claim("cabify", 99, 102, true, true), "Anterior a activación");
        check(!session.claim("cabify", 110, 102, true, true), "Marca futura");
        check(!session.claim("cabify", 101, 15102, true, true), "Evento antiguo");
        check(!session.claim("cabify", 101, 102, false, true), "No cumple");
        check(!session.claim("cabify", 101, 102, true, false), "Sin acción utilizable");
        check(session.claim("uber", 101, 102, true, true), "Primera coincidencia");
        check(!session.claim("cabify", 102, 103, true, true), "Oferta simultánea");
        check(!session.claim("uber", 103, 104, true, true), "Repetición");
        session.arm(200, new String[]{"visible"});
        session.removed("visible");
        check(session.claim("visible", 201, 203, true, true), "Clave reutilizada tras retirada");
        session.arm(300, new String[]{});
        session.stop();
        check(!session.claim("cabify", 301, 302, true, true), "Modo desactivado");
        check(NextOffer.acceptLabel(" ACEPTAR VIAJE "), "Etiqueta explícita");
        check(!NextOffer.acceptLabel("No aceptar") && !NextOffer.acceptLabel("Ver oferta")
                && !NextOffer.acceptLabel("Aceptar términos") && !NextOffer.acceptLabel(null), "Otras acciones");
        System.out.println(checks + " pruebas de aceptación correctas");
    }
}
