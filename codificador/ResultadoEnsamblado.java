package ensamblador.codificador;

import ensamblador.simbolos.ReferenciaPendiente;
import ensamblador.simbolos.Simbolo;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Resultado completo del ensamblado (Etapas 4 y 5): listado hexadecimal, tabla de símbolos,
 * tabla de referencias cruzadas, advertencias y bytes finales de .data y .text.
 */
public class ResultadoEnsamblado {
    public static final class LineaCodificada {
        private final int numeroLinea;
        private final String direccionHex;
        private final String textoFuente;
        private final String codigoHex;

        public LineaCodificada(int numeroLinea, String direccionHex, String textoFuente, String codigoHex) {
            this.numeroLinea = numeroLinea;
            this.direccionHex = direccionHex;
            this.textoFuente = textoFuente;
            this.codigoHex = codigoHex;
        }

        public int getNumeroLinea() { return numeroLinea; }
        public String getDireccionHex() { return direccionHex; }
        public String getTextoFuente() { return textoFuente; }
        public String getCodigoHex() { return codigoHex; }
    }

    private final List<LineaCodificada> lineas;
    private final Map<String, Simbolo> tablaSimbolos;
    private final List<ReferenciaPendiente> referencias;
    private final List<String> advertencias;
    private final byte[] bytesData;
    private final byte[] bytesText;

    public ResultadoEnsamblado(List<LineaCodificada> lineas,
                               Map<String, Simbolo> tablaSimbolos,
                               List<ReferenciaPendiente> referencias,
                               List<String> advertencias,
                               byte[] bytesData,
                               byte[] bytesText) {
        this.lineas = Collections.unmodifiableList(lineas);
        this.tablaSimbolos = Collections.unmodifiableMap(tablaSimbolos);
        this.referencias = Collections.unmodifiableList(referencias);
        this.advertencias = Collections.unmodifiableList(advertencias);
        this.bytesData = bytesData;
        this.bytesText = bytesText;
    }

    public List<LineaCodificada> getLineas() { return lineas; }
    public Map<String, Simbolo> getTablaSimbolos() { return tablaSimbolos; }
    public List<ReferenciaPendiente> getReferencias() { return referencias; }
    public List<String> getAdvertencias() { return advertencias; }
    public byte[] getBytesData() { return bytesData; }
    public byte[] getBytesText() { return bytesText; }
}
