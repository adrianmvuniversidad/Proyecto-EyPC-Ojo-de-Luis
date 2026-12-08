package ensamblador.sintactico;

/**
 * Excepción lanzada cuando la estructura sintáctica de una línea ensamblador es inválida.
 */
public class ErrorSintacticoException extends Exception {
    private final int numeroLinea;

    public ErrorSintacticoException(int numeroLinea, String mensaje) {
        super("Error sintáctico en línea " + numeroLinea + ": " + mensaje);
        this.numeroLinea = numeroLinea;
    }

    public int getNumeroLinea() { return numeroLinea; }
}
