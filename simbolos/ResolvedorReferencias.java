package ensamblador.simbolos;

import ensamblador.codificador.ErrorCodificacionException;
import java.util.List;
import java.util.Map;

/**
 * Interfaz del mecanismo de resolución de referencias pendientes (Backpatching - Etapa 5).
 */
public interface ResolvedorReferencias {
    boolean resolverReferencias(
        List<Byte> codigoMaquina,
        Map<String, Simbolo> tablaSimbolos,
        List<ReferenciaPendiente> referencias
    ) throws ErrorCodificacionException;
}
