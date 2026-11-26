package cl.awsdcraft.backend.servicio;

/**
 * Validacion del RUN chileno mediante su digito verificador (modulo 11).
 * Es la misma regla que aplica el frontend, repetida aqui porque el backend
 * no puede confiar en que los datos lleguen ya validados desde el navegador.
 */
public final class ValidadorRun {

    private ValidadorRun() {
    }

    /** true si el RUN (sin puntos ni guion, por ejemplo 190110229) es valido. */
    public static boolean esValido(String run) {
        if (run == null) {
            return false;
        }

        String limpio = run.trim().toUpperCase();
        if (!limpio.matches("^[0-9]+[0-9K]$") || limpio.length() < 7 || limpio.length() > 9) {
            return false;
        }

        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char digitoVerificador = limpio.charAt(limpio.length() - 1);

        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += multiplo * Character.getNumericValue(cuerpo.charAt(i));
            multiplo = multiplo < 7 ? multiplo + 1 : 2;
        }

        int resto = 11 - (suma % 11);
        char esperado = switch (resto) {
            case 11 -> '0';
            case 10 -> 'K';
            default -> Character.forDigit(resto, 10);
        };

        return digitoVerificador == esperado;
    }
}
