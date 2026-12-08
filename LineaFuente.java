package ensamblador.archivos;

/**
 * Representa una línea leída del archivo fuente con su texto original y número de línea físico (base 1).
 */
public class LineaFuente {
    private final int numeroLinea;
    private final String texto;

    public LineaFuente(int numeroLinea, String texto) {
        this.numeroLinea = numeroLinea;
        this.texto = texto;
    }

    public int getNumeroLinea() {
        return numeroLinea;
    }

    public String getTexto() {
        return texto;
    }

    @Override
    public String toString() {
        return numeroLinea + ": " + texto;
    }
}
