package ensamblador.simbolos;

/**
 * Representa un símbolo/etiqueta en la tabla de símbolos (Etapa 5).
 */
public class Simbolo {
    private String nombre;
    private String seccion; // "TEXT" o "DATA"
    private long direccion; // uint32_t sin signo representado en long
    private boolean definida;
    private boolean usada;
    private int lineaDefinicion;

    public Simbolo(String nombre, long direccion, boolean definida) {
        this(nombre, "TEXT", direccion, definida, 0);
    }

    public Simbolo(String nombre, String seccion, long direccion, boolean definida, int lineaDefinicion) {
        this.nombre = nombre;
        this.seccion = seccion;
        this.direccion = direccion;
        this.definida = definida;
        this.usada = false;
        this.lineaDefinicion = lineaDefinicion;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getSeccion() { return seccion; }
    public void setSeccion(String seccion) { this.seccion = seccion; }

    public long getDireccion() { return direccion; }
    public void setDireccion(long direccion) { this.direccion = direccion; }

    public boolean isDefinida() { return definida; }
    public void setDefinida(boolean definida) { this.definida = definida; }

    public boolean isUsada() { return usada; }
    public void setUsada(boolean usada) { this.usada = usada; }

    public int getLineaDefinicion() { return lineaDefinicion; }
    public void setLineaDefinicion(int lineaDefinicion) { this.lineaDefinicion = lineaDefinicion; }

    @Override
    public String toString() {
        return String.format("%-15s | Dir: 0x%04X (%d) | %s | Usada: %s",
                nombre, direccion, direccion,
                definida ? "Definida" : "No definida",
                usada ? "Sí" : "No");
    }
}
