package ensamblador.sintactico;

import ensamblador.analizador.TipoToken;
import ensamblador.analizador.Token;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Parser sintáctico: agrupa tokens, valida la gramática y construye objetos Instruccion.
 */
public class AnalizadorSintactico {

    private static final Set<String> PREFIJOS_REPETICION = Set.of(
        "REP", "REPE", "REPZ", "REPNE", "REPNZ"
    );

    public List<Instruccion> analizarTodo(List<List<Token>> lineasTokens) throws ErrorSintacticoException {
        List<Instruccion> programa = new ArrayList<>();
        for (List<Token> tokens : lineasTokens) {
            Instruccion inst = analizarLinea(tokens);
            if (inst != null) {
                programa.add(inst);
            }
        }
        return programa;
    }

    public Instruccion analizarLinea(List<Token> tokens) throws ErrorSintacticoException {
        if (tokens == null || tokens.isEmpty()) {
            return null;
        }

        int numLinea = tokens.get(0).getNumeroLinea();

        List<Token> limpios = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getTipo() != TipoToken.COMENTARIO && t.getTipo() != TipoToken.FIN_LINEA) {
                limpios.add(t);
            }
        }

        if (limpios.isEmpty()) {
            return null;
        }

        Instruccion instruccion = new Instruccion(numLinea);
        int idx = 0;

        // 1. Etiqueta inicial (IDENTIFICADOR + DOS_PUNTOS)
        if (limpios.size() >= 2
                && limpios.get(0).getTipo() == TipoToken.IDENTIFICADOR
                && limpios.get(1).getTipo() == TipoToken.DOS_PUNTOS) {
            instruccion.setEtiqueta(limpios.get(0).getLexema());
            idx = 2;
            if (idx >= limpios.size()) {
                return instruccion;
            }
        }

        Token actual = limpios.get(idx);

        // 2. Directivas (BITS, SECTION, DB, DW, DD, etc.)
        if (actual.getTipo() == TipoToken.DIRECTIVA) {
            String dir = actual.getLexema().toUpperCase(Locale.ROOT);
            instruccion.setDirectiva(dir);
            idx++;
            if (idx >= limpios.size()) {
                throw new ErrorSintacticoException(numLinea,
                        "La directiva '" + dir + "' requiere argumentos.");
            }
            parsearArgumentosDirectiva(instruccion, limpios.subList(idx, limpios.size()), numLinea);
            return instruccion;
        }

        // 3. Prefijos opcionales (REP, REPE, REPNE...)
        if (actual.getTipo() == TipoToken.MNEMONICO
                && PREFIJOS_REPETICION.contains(actual.getLexema().toUpperCase(Locale.ROOT))) {
            instruccion.setPrefijo(actual.getLexema());
            idx++;
            if (idx >= limpios.size()) {
                throw new ErrorSintacticoException(numLinea,
                        "El prefijo '" + actual.getLexema() + "' debe ir acompañado de una instrucción.");
            }
            actual = limpios.get(idx);
        }

        // 4. Mnemónico principal
        if (actual.getTipo() != TipoToken.MNEMONICO) {
            throw new ErrorSintacticoException(numLinea,
                    "Se esperaba un mnemónico o directiva válida, pero se encontró '" + actual.getLexema() + "'");
        }

        instruccion.setMnemonico(actual.getLexema());
        idx++;

        if (idx >= limpios.size()) {
            return instruccion;
        }

        // 5. Operandos separados por COMA
        List<Token> bufferOp = new ArrayList<>();
        int corchetes = 0;

        for (int i = idx; i < limpios.size(); i++) {
            Token t = limpios.get(i);
            if (t.getTipo() == TipoToken.CORCHETE_ABRE) {
                corchetes++;
                bufferOp.add(t);
            } else if (t.getTipo() == TipoToken.CORCHETE_CIERRA) {
                corchetes--;
                if (corchetes < 0) {
                    throw new ErrorSintacticoException(numLinea, "Corchete de cierre ']' sin apertura.");
                }
                bufferOp.add(t);
            } else if (t.getTipo() == TipoToken.COMA && corchetes == 0) {
                if (bufferOp.isEmpty()) {
                    throw new ErrorSintacticoException(numLinea, "Operando faltante antes de la coma ','.");
                }
                instruccion.agregarOperando(construirOperando(bufferOp, numLinea));
                bufferOp.clear();
            } else {
                bufferOp.add(t);
            }
        }

        if (corchetes != 0) {
            throw new ErrorSintacticoException(numLinea, "Corchete de apertura '[' sin cerrar.");
        }

        if (bufferOp.isEmpty()) {
            throw new ErrorSintacticoException(numLinea, "Falta operando después de la coma ','.");
        }

        instruccion.agregarOperando(construirOperando(bufferOp, numLinea));

        if (instruccion.getOperandos().size() > 2) {
            throw new ErrorSintacticoException(numLinea,
                    "Demasiados operandos para '" + instruccion.getMnemonico() + "'.");
        }

        return instruccion;
    }

    private void parsearArgumentosDirectiva(Instruccion inst, List<Token> args, int numLinea)
            throws ErrorSintacticoException {
        String dir = inst.getDirectiva();

        if (dir.equals("SECTION") || dir.equals("SEGMENT")) {
            if (args.size() != 1 || args.get(0).getTipo() != TipoToken.IDENTIFICADOR) {
                throw new ErrorSintacticoException(numLinea,
                        "Se esperaba el nombre de sección (ej. .data o .text).");
            }
            inst.agregarOperando(new Operando(TipoOperando.ETIQUETA, args.get(0).getLexema(), 0));
            return;
        }

        if (dir.equals("BITS")) {
            if (args.size() != 1 || args.get(0).getTipo() != TipoToken.NUMERO) {
                throw new ErrorSintacticoException(numLinea, "BITS requiere un operando numérico (ej. BITS 32).");
            }
            inst.agregarOperando(new Operando(TipoOperando.INMEDIATO, args.get(0).getLexema(), 32));
            return;
        }

        int tamBits = dir.equals("DB") ? 8 : (dir.equals("DW") ? 16 : 32);
        List<Token> item = new ArrayList<>();

        for (Token t : args) {
            if (t.getTipo() == TipoToken.COMA) {
                if (item.isEmpty()) {
                    throw new ErrorSintacticoException(numLinea, "Elemento vacío en directiva " + dir);
                }
                agregarDatoDirectiva(inst, item, tamBits, numLinea);
                item.clear();
            } else {
                item.add(t);
            }
        }
        if (item.isEmpty()) {
            throw new ErrorSintacticoException(numLinea, "Coma final inesperada en directiva " + dir);
        }
        agregarDatoDirectiva(inst, item, tamBits, numLinea);
    }

    private void agregarDatoDirectiva(Instruccion inst, List<Token> item, int tamBits, int numLinea)
            throws ErrorSintacticoException {
        if (item.size() == 1 && item.get(0).getTipo() == TipoToken.CADENA) {
            String texto = item.get(0).getLexema();
            for (int k = 0; k < texto.length(); k++) {
                inst.agregarOperando(new Operando(TipoOperando.INMEDIATO,
                        String.valueOf((int) texto.charAt(k)), 8));
            }
            return;
        }
        Operando op = construirOperando(item, numLinea);
        if (op.getTipo() != TipoOperando.INMEDIATO) {
            throw new ErrorSintacticoException(numLinea, "Las directivas de datos solo admiten constantes o cadenas.");
        }
        inst.agregarOperando(new Operando(TipoOperando.INMEDIATO, op.getValor(), tamBits));
    }

    private Operando construirOperando(List<Token> subTokens, int numLinea) throws ErrorSintacticoException {
        Token t0 = subTokens.get(0);

        if (subTokens.size() == 1 && t0.getTipo() == TipoToken.REGISTRO) {
            String reg = t0.getLexema().toUpperCase(Locale.ROOT);
            return new Operando(TipoOperando.REGISTRO, reg, determinarTamanoRegistro(reg));
        }

        if (subTokens.size() == 1 && t0.getTipo() == TipoToken.NUMERO) {
            return new Operando(TipoOperando.INMEDIATO, t0.getLexema(), 32);
        }

        if (subTokens.size() == 2
                && t0.getTipo() == TipoToken.OPERADOR
                && (t0.getLexema().equals("+") || t0.getLexema().equals("-"))
                && subTokens.get(1).getTipo() == TipoToken.NUMERO) {
            return new Operando(TipoOperando.INMEDIATO, t0.getLexema() + subTokens.get(1).getLexema(), 32);
        }

        int inicioCorchete = 0;
        int tamanoMem = 0;

        if (t0.getTipo() == TipoToken.IDENTIFICADOR && subTokens.size() > 1) {
            String cal = t0.getLexema().toUpperCase(Locale.ROOT);
            if (cal.equals("BYTE")) {
                tamanoMem = 8;
                inicioCorchete = 1;
            } else if (cal.equals("WORD")) {
                tamanoMem = 16;
                inicioCorchete = 1;
            } else if (cal.equals("DWORD")) {
                tamanoMem = 32;
                inicioCorchete = 1;
            }
        }

        if (subTokens.get(inicioCorchete).getTipo() == TipoToken.CORCHETE_ABRE
                && subTokens.get(subTokens.size() - 1).getTipo() == TipoToken.CORCHETE_CIERRA) {
            List<Token> interior = subTokens.subList(inicioCorchete + 1, subTokens.size() - 1);
            if (interior.isEmpty()) {
                throw new ErrorSintacticoException(numLinea, "Direccionamiento de memoria vacío '[]'.");
            }
            return parsearDireccionMemoria(interior, tamanoMem, numLinea);
        }

        if (subTokens.size() == 1 && t0.getTipo() == TipoToken.IDENTIFICADOR) {
            return new Operando(TipoOperando.ETIQUETA, t0.getLexema(), 32);
        }

        throw new ErrorSintacticoException(numLinea,
                "Operando sintácticamente inválido cerca de '" + t0.getLexema() + "'");
    }

    private Operando parsearDireccionMemoria(List<Token> interior, int tamanoMem, int numLinea)
            throws ErrorSintacticoException {
        StringBuilder repr = new StringBuilder("[");
        for (Token t : interior) {
            repr.append(t.getLexema());
        }
        repr.append("]");

        if (interior.size() == 1 && interior.get(0).getTipo() == TipoToken.REGISTRO) {
            String regBase = interior.get(0).getLexema().toUpperCase(Locale.ROOT);
            return new Operando(TipoOperando.MEMORIA, repr.toString(), tamanoMem, regBase, 0, null);
        }

        if (interior.size() == 1 && interior.get(0).getTipo() == TipoToken.IDENTIFICADOR) {
            return new Operando(TipoOperando.MEMORIA, repr.toString(), tamanoMem, null, 0, interior.get(0).getLexema());
        }

        if (interior.size() == 3
                && interior.get(0).getTipo() == TipoToken.REGISTRO
                && interior.get(1).getTipo() == TipoToken.OPERADOR
                && interior.get(2).getTipo() == TipoToken.NUMERO) {
            String regBase = interior.get(0).getLexema().toUpperCase(Locale.ROOT);
            String op = interior.get(1).getLexema();
            if (!op.equals("+") && !op.equals("-")) {
                throw new ErrorSintacticoException(numLinea, "Operador inválido en direccionamiento: " + op);
            }
            int disp = (int) parsearEntero(interior.get(2).getLexema(), numLinea);
            if (op.equals("-")) disp = -disp;
            return new Operando(TipoOperando.MEMORIA, repr.toString(), tamanoMem, regBase, disp, null);
        }

        throw new ErrorSintacticoException(numLinea,
                "Modo de direccionamiento no válido o mal formado: " + repr);
    }

    private long parsearEntero(String lexema, int numLinea) throws ErrorSintacticoException {
        try {
            String s = lexema.toLowerCase(Locale.ROOT);
            if (s.startsWith("0x")) return Long.parseLong(s.substring(2), 16);
            if (s.endsWith("h")) return Long.parseLong(s.substring(0, s.length() - 1), 16);
            return Long.parseLong(s, 10);
        } catch (NumberFormatException e) {
            throw new ErrorSintacticoException(numLinea, "Número inválido: " + lexema);
        }
    }

    private int determinarTamanoRegistro(String reg) {
        if (reg.startsWith("E") && reg.length() == 3 && !reg.equals("ES")) return 32;
        if (reg.endsWith("L") || reg.endsWith("H")) return 8;
        return 16;
    }
}
