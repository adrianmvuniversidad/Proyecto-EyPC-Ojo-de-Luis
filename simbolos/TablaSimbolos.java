package ensamblador.simbolos;

import ensamblador.codificador.ErrorCodificacionException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Administra los símbolos y etiquetas declaradas, detectando duplicados, no definidos y sin usar.
 */
public class TablaSimbolos {
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

    public void registrarDefinicion(String nombre, String seccion, long direccion, int numeroLinea)
            throws ErrorCodificacionException {
        Simbolo existente = simbolos.get(nombre);
        if (existente != null && existente.isDefinida()) {
            throw new ErrorCodificacionException(numeroLinea,
                    "Etiqueta o símbolo duplicado: '" + nombre + "' (definido previamente en línea "
                            + existente.getLineaDefinicion() + ")");
        }
        if (existente != null) {
            existente.setSeccion(seccion);
            existente.setDireccion(direccion);
            existente.setDefinida(true);
            existente.setLineaDefinicion(numeroLinea);
        } else {
            simbolos.put(nombre, new Simbolo(nombre, seccion, direccion, true, numeroLinea));
        }
    }

    public Simbolo buscar(String nombre) {
        return simbolos.get(nombre);
    }

    public boolean existeYDefinida(String nombre) {
        Simbolo s = simbolos.get(nombre);
        return s != null && s.isDefinida();
    }

    public List<String> obtenerEtiquetasNoUsadas() {
        List<String> noUsadas = new ArrayList<>();
        for (Simbolo s : simbolos.values()) {
            if (s.isDefinida() && !s.isUsada()) {
                noUsadas.add(s.getNombre());
            }
        }
        return noUsadas;
    }

    public Map<String, Simbolo> comoMapa() {
        return Collections.unmodifiableMap(simbolos);
    }
}
