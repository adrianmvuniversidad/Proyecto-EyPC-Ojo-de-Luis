package ensamblador.sintactico;

/**
 * Representación estructurada de un operando (tipo, valor, tamaño y componentes de memoria).
 */
public class Operando {
    private final TipoOperando tipo;
    private final String valor;
    private final int tamano; // 8, 16, 32 bits

    private final String registroBase;
    private final int desplazamiento;
    private final String simboloReferenciado;

    public Operando(TipoOperando tipo, String valor, int tamano) {
        this(tipo, valor, tamano, null, 0, null);
    }

    public Operando(TipoOperando tipo, String valor, int tamano,
                    String registroBase, int desplazamiento, String simboloReferenciado) {
        this.tipo = tipo;
        this.valor = valor;
        this.tamano = tamano;
        this.registroBase = registroBase;
        this.desplazamiento = desplazamiento;
        this.simboloReferenciado = simboloReferenciado;
    }

    public TipoOperando getTipo() { return tipo; }
    public String getValor() { return valor; }
    public int getTamano() { return tamano; }
    public String getRegistroBase() { return registroBase; }
    public int getDesplazamiento() { return desplazamiento; }
    public String getSimboloReferenciado() { return simboloReferenciado; }

    @Override
    public String toString() {
        return tipo + "(" + valor + ", " + tamano + "b)";
    }
}
