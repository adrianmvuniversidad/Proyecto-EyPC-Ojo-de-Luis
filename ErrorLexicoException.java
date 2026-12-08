package ensamblador.analizador;

/**
 * Excepción lanzada ante un carácter inválido, número mal formado o cadena sin cerrar.
 */
public class ErrorLexicoException extends Exception {
    private final int numeroLinea;
    private final int columna;

    public ErrorLexicoException(int numeroLinea, int columna, String mensaje) {
        super("Error léxico en línea " + numeroLinea + ", columna " + columna + ": " + mensaje);
        this.numeroLinea = numeroLinea;
        this.columna = columna;
    }

    public int getNumeroLinea() { return numeroLinea; }
    public int getColumna() { return columna; }
}
