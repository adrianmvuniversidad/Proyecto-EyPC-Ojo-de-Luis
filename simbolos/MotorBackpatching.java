package ensamblador.simbolos;

import ensamblador.codificador.ErrorCodificacionException;
import java.util.List;
import java.util.Map;

/**
 * Implementación del algoritmo de Backpatching (Etapa 5):
 * Calcula desplazamientos relativos con signo, valida rangos y escribe en little-endian en el búfer.
 */
public class MotorBackpatching implements ResolvedorReferencias {

    @Override
    public boolean resolverReferencias(List<Byte> codigoMaquina,
                                       Map<String, Simbolo> tablaSimbolos,
                                       List<ReferenciaPendiente> referencias)
            throws ErrorCodificacionException {

        for (ReferenciaPendiente ref : referencias) {
            Simbolo destino = tablaSimbolos.get(ref.getNombreEtiqueta());
            if (destino == null || !destino.isDefinida()) {
                throw new ErrorCodificacionException(ref.getNumeroLinea(),
                        "Símbolo o etiqueta no definida: '" + ref.getNombreEtiqueta() + "'");
            }
            if (!"TEXT".equals(destino.getSeccion())) {
                throw new ErrorCodificacionException(ref.getNumeroLinea(),
                        "La etiqueta destino '" + ref.getNombreEtiqueta() + "' no pertenece a la sección .text.");
            }

            destino.setUsada(true);

            long desplazamiento = destino.getDireccion() - ref.getDireccionSiguienteInstruccion();
            int tam = ref.getTamanoDesplazamiento();

            if (tam == 1) {
                if (desplazamiento < Byte.MIN_VALUE || desplazamiento > Byte.MAX_VALUE) {
                    throw new ErrorCodificacionException(ref.getNumeroLinea(),
                            "Desplazamiento rel8 fuera de rango [-128, 127] hacia '"
                                    + ref.getNombreEtiqueta() + "': " + desplazamiento);
                }
            } else if (tam == 4) {
                if (desplazamiento < Integer.MIN_VALUE || desplazamiento > Integer.MAX_VALUE) {
                    throw new ErrorCodificacionException(ref.getNumeroLinea(),
                            "Desplazamiento rel32 fuera de rango hacia '"
                                    + ref.getNombreEtiqueta() + "': " + desplazamiento);
                }
            } else {
                throw new ErrorCodificacionException(ref.getNumeroLinea(),
                        "Tamaño de desplazamiento no soportado: " + tam + " bytes.");
            }

            int pos = ref.getPosicionDesplazamiento();
            if (pos < 0 || pos + tam > codigoMaquina.size()) {
                throw new ErrorCodificacionException(ref.getNumeroLinea(),
                        "Posición de backpatching inválida en el búfer: " + pos);
            }

            for (int i = 0; i < tam; i++) {
                byte b = (byte) ((desplazamiento >> (i * 8)) & 0xFF);
                codigoMaquina.set(pos + i, b);
            }

            ref.setResuelta(true);
        }

        for (ReferenciaPendiente ref : referencias) {
            if (!ref.isResuelta()) {
                throw new ErrorCodificacionException(ref.getNumeroLinea(),
                        "Referencia sin resolver hacia '" + ref.getNombreEtiqueta() + "'");
            }
        }

        return true;
    }
}
