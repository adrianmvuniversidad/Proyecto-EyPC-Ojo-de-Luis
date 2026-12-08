package ensamblador.analizador;

/**
 * Categorías léxicas válidas del ensamblador IA-32.
 */
public enum TipoToken {
    MNEMONICO,
    REGISTRO,
    IDENTIFICADOR,
    NUMERO,
    COMA,
    CORCHETE_ABRE,
    CORCHETE_CIERRA,
    OPERADOR,
    DIRECTIVA,
    DOS_PUNTOS,
    CADENA,
    COMENTARIO,
    FIN_LINEA
}
