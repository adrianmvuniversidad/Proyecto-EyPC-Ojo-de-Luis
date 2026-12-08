package ensamblador.analizador;

import ensamblador.archivos.LineaFuente;
import ensamblador.tablas.Tablas;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Analizador léxico estricto: divide cada línea en tokens válidos o lanza ErrorLexicoException.
 */
public class AnalizadorLexico {
    private final Tablas tablas;

    public AnalizadorLexico() {
        this.tablas = new Tablas();
    }

    public AnalizadorLexico(Tablas tablas) {
        this.tablas = tablas;
    }

    public List<List<Token>> tokenizar(List<LineaFuente> lineas) throws ErrorLexicoException {
        List<List<Token>> resultado = new ArrayList<>();
        for (LineaFuente lf : lineas) {
            resultado.add(tokenizarLinea(lf.getTexto(), lf.getNumeroLinea()));
        }
        return resultado;
    }

    public List<Token> tokenizarLinea(String texto, int numLinea) throws ErrorLexicoException {
        List<Token> tokens = new ArrayList<>();
        if (texto == null) {
            tokens.add(new Token(TipoToken.FIN_LINEA, "\n", numLinea, 1));
            return tokens;
        }

        int n = texto.length();
        int i = 0;

        while (i < n) {
            char c = texto.charAt(i);

            if (c == ' ' || c == '\t' || c == '\r') {
                i++;
                continue;
            }

            if (c == ';') {
                tokens.add(new Token(TipoToken.COMENTARIO, texto.substring(i), numLinea, i + 1));
                break;
            }

            if (c == ',') {
                tokens.add(new Token(TipoToken.COMA, ",", numLinea, i + 1));
                i++;
                continue;
            }

            if (c == ':') {
                tokens.add(new Token(TipoToken.DOS_PUNTOS, ":", numLinea, i + 1));
                i++;
                continue;
            }

            if (c == '[') {
                tokens.add(new Token(TipoToken.CORCHETE_ABRE, "[", numLinea, i + 1));
                i++;
                continue;
            }

            if (c == ']') {
                tokens.add(new Token(TipoToken.CORCHETE_CIERRA, "]", numLinea, i + 1));
                i++;
                continue;
            }

            if (c == '+' || c == '-' || c == '*') {
                tokens.add(new Token(TipoToken.OPERADOR, String.valueOf(c), numLinea, i + 1));
                i++;
                continue;
            }

            if (c == '"' || c == '\'') {
                char comilla = c;
                int inicioCol = i + 1;
                i++;
                StringBuilder sb = new StringBuilder();
                boolean cerrada = false;
                while (i < n) {
                    char actual = texto.charAt(i);
                    if (actual == comilla) {
                        cerrada = true;
                        i++;
                        break;
                    }
                    sb.append(actual);
                    i++;
                }
                if (!cerrada) {
                    throw new ErrorLexicoException(numLinea, inicioCol, "Cadena literal sin cerrar.");
                }
                tokens.add(new Token(TipoToken.CADENA, sb.toString(), numLinea, inicioCol));
                continue;
            }

            if (Character.isDigit(c)) {
                int inicio = i;
                while (i < n && Character.isLetterOrDigit(texto.charAt(i))) {
                    i++;
                }
                String lex = texto.substring(inicio, i);
                int base = validarNumero(lex, numLinea, inicio + 1);
                tokens.add(new Token(TipoToken.NUMERO, lex, numLinea, inicio + 1, base));
                continue;
            }

            if (Character.isLetter(c) || c == '_' || c == '.') {
                int inicio = i;
                while (i < n && (Character.isLetterOrDigit(texto.charAt(i))
                        || texto.charAt(i) == '_' || texto.charAt(i) == '.')) {
                    i++;
                }
                String lex = texto.substring(inicio, i);
                TipoToken tipo;
                if (tablas.esDirectiva(lex)) {
                    tipo = TipoToken.DIRECTIVA;
                } else if (tablas.esRegistro(lex)) {
                    tipo = TipoToken.REGISTRO;
                } else if (tablas.esMnemonico(lex)) {
                    tipo = TipoToken.MNEMONICO;
                } else {
                    tipo = TipoToken.IDENTIFICADOR;
                }
                tokens.add(new Token(tipo, lex, numLinea, inicio + 1));
                continue;
            }

            throw new ErrorLexicoException(numLinea, i + 1, "Carácter no reconocido: '" + c + "'");
        }

        tokens.add(new Token(TipoToken.FIN_LINEA, "\n", numLinea, n + 1));
        return tokens;
    }

    private int validarNumero(String lex, int linea, int col) throws ErrorLexicoException {
        String s = lex.toLowerCase(Locale.ROOT);
        if (s.startsWith("0x")) {
            String cuerpo = s.substring(2);
            if (cuerpo.isEmpty() || !cuerpo.matches("[0-9a-f]+")) {
                throw new ErrorLexicoException(linea, col, "Número hexadecimal mal formado: '" + lex + "'");
            }
            return 16;
        }
        if (s.endsWith("h")) {
            String cuerpo = s.substring(0, s.length() - 1);
            if (cuerpo.isEmpty() || !cuerpo.matches("[0-9a-f]+")) {
                throw new ErrorLexicoException(linea, col, "Número hexadecimal mal formado: '" + lex + "'");
            }
            return 16;
        }
        if (!s.matches("[0-9]+")) {
            throw new ErrorLexicoException(linea, col, "Número decimal mal formado: '" + lex + "'");
        }
        return 10;
    }
}
