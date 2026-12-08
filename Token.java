package ensamblador.analizador;

/**
 * Token léxico generado a partir de una línea fuente.
 */
public class Token {
    private final TipoToken tipo;
    private final String lexema;
    private final int numeroLinea;
    private final int columna;
    private final int baseNumerica; // 10, 16 o 0 si no es número

    public Token(TipoToken tipo, String lexema, int numeroLinea, int columna) {
        this(tipo, lexema, numeroLinea, columna, 0);
    }

    public Token(TipoToken tipo, String lexema, int numeroLinea, int columna, int baseNumerica) {
        this.tipo = tipo;
        this.lexema = lexema;
        this.numeroLinea = numeroLinea;
        this.columna = columna;
        this.baseNumerica = baseNumerica;
    }

    public TipoToken getTipo() { return tipo; }
    public String getLexema() { return lexema; }
    public int getNumeroLinea() { return numeroLinea; }
    public int getColumna() { return columna; }
    public int getBaseNumerica() { return baseNumerica; }

    @Override
    public String toString() {
        return tipo + "('" + lexema + "' @ L" + numeroLinea + ":C" + columna + ")";
    }
}
