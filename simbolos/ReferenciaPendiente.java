package ensamblador.simbolos;

/**
 * Registro en la tabla de referencias cruzadas para resolver saltos mediante backpatching (Etapa 5).
 */
public class ReferenciaPendiente {
    private String nombreEtiqueta;
    private int posicionDesplazamiento;
    private long direccionSiguienteInstruccion;
    private int tamanoDesplazamiento; // 1 byte (rel8) o 4 bytes (rel32)
    private int numeroLinea;
    private boolean resuelta;

    public ReferenciaPendiente(String nombreEtiqueta, int posicionDesplazamiento,
                               long direccionSiguienteInstruccion, int tamanoDesplazamiento,
                               int numeroLinea) {
        this.nombreEtiqueta = nombreEtiqueta;
        this.posicionDesplazamiento = posicionDesplazamiento;
        this.direccionSiguienteInstruccion = direccionSiguienteInstruccion;
        this.tamanoDesplazamiento = tamanoDesplazamiento;
        this.numeroLinea = numeroLinea;
        this.resuelta = false;
    }

    public String getNombreEtiqueta() { return nombreEtiqueta; }
    public void setNombreEtiqueta(String nombreEtiqueta) { this.nombreEtiqueta = nombreEtiqueta; }

    public int getPosicionDesplazamiento() { return posicionDesplazamiento; }
    public void setPosicionDesplazamiento(int posicionDesplazamiento) {
        this.posicionDesplazamiento = posicionDesplazamiento;
    }

    public long getDireccionSiguienteInstruccion() { return direccionSiguienteInstruccion; }
    public void setDireccionSiguienteInstruccion(long direccionSiguienteInstruccion) {
        this.direccionSiguienteInstruccion = direccionSiguienteInstruccion;
    }

    public int getTamanoDesplazamiento() { return tamanoDesplazamiento; }
    public void setTamanoDesplazamiento(int tamanoDesplazamiento) {
        this.tamanoDesplazamiento = tamanoDesplazamiento;
    }

    public int getNumeroLinea() { return numeroLinea; }
    public void setNumeroLinea(int numeroLinea) { this.numeroLinea = numeroLinea; }

    public boolean isResuelta() { return resuelta; }
    public void setResuelta(boolean resuelta) { this.resuelta = resuelta; }

    @Override
    public String toString() {
        return String.format("%-12s | PosBuf: %d | DirSig: %d | Tam: %dB | Línea: %d | %s",
                nombreEtiqueta, posicionDesplazamiento, direccionSiguienteInstruccion,
                tamanoDesplazamiento, numeroLinea, resuelta ? "Resuelta" : "Pendiente");
    }
}
