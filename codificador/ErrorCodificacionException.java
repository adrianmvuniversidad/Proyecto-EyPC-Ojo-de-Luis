package ensamblador.codificador;

/**
 * Excepción lanzada cuando ocurre un error durante la traducción a código máquina IA-32.
 */
public class ErrorCodificacionException extends Exception {
    private final int numeroLinea;

    public ErrorCodificacionException(int numeroLinea, String mensaje) {
        super("Error de codificación en línea " + numeroLinea + ": " + mensaje);
        this.numeroLinea = numeroLinea;
    }

    public int getNumeroLinea() { return numeroLinea; }
}
