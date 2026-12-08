package ensamblador.sintactico;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Representa una línea ensamblada sintácticamente (puede contener etiqueta, directiva o instrucción).
 */
public class Instruccion {
    private final int numeroLinea;
    private String etiqueta;
    private String directiva;
    private String prefijo;
    private String mnemonico;
    private final List<Operando> operandos;

    public Instruccion(int numeroLinea) {
        this.numeroLinea = numeroLinea;
        this.operandos = new ArrayList<>();
    }

    public Instruccion(int numeroLinea, String mnemonico) {
        this.numeroLinea = numeroLinea;
        this.mnemonico = mnemonico.toUpperCase();
        this.operandos = new ArrayList<>();
    }

    public void agregarOperando(Operando operando) {
        operandos.add(operando);
    }

    public int getNumeroLinea() { return numeroLinea; }
    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta; }
    public String getDirectiva() { return directiva; }
    public void setDirectiva(String directiva) {
        this.directiva = directiva != null ? directiva.toUpperCase() : null;
    }
    public String getPrefijo() { return prefijo; }
    public void setPrefijo(String prefijo) {
        this.prefijo = prefijo != null ? prefijo.toUpperCase() : null;
    }
    public String getMnemonico() { return mnemonico; }
    public void setMnemonico(String mnemonico) {
        this.mnemonico = mnemonico != null ? mnemonico.toUpperCase() : null;
    }

    public List<Operando> getOperandos() {
        return Collections.unmodifiableList(operandos);
    }

    @Override
    public String toString() {
        return "Línea " + numeroLinea + ": "
                + (etiqueta != null ? etiqueta + ": " : "")
                + (directiva != null ? directiva + " " : "")
                + (mnemonico != null ? mnemonico + " " : "")
                + operandos;
    }
}
