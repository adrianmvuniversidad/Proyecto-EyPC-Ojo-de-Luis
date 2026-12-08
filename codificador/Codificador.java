package ensamblador.codificador;

import ensamblador.archivos.LineaFuente;
import ensamblador.simbolos.MotorBackpatching;
import ensamblador.simbolos.ReferenciaPendiente;
import ensamblador.simbolos.ResolvedorReferencias;
import ensamblador.simbolos.Simbolo;
import ensamblador.simbolos.TablaSimbolos;
import ensamblador.sintactico.Instruccion;
import ensamblador.sintactico.Operando;
import ensamblador.sintactico.TipoOperando;
import ensamblador.tablas.Tablas;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Codificador IA-32 integrado con Tabla de Símbolos, Referencias Cruzadas y Backpatching (Etapas 4 y 5).
 */
public class Codificador {

    private static final class ReferenciaDato {
        final int posEnText;
        final String simbolo;
        final int linea;

        ReferenciaDato(int posEnText, String simbolo, int linea) {
            this.posEnText = posEnText;
            this.simbolo = simbolo;
            this.linea = linea;
        }
    }

    private final Tablas tablas;
    private final ResolvedorReferencias resolvedor;

    public Codificador() {
        this(new Tablas(), new MotorBackpatching());
    }

    public Codificador(Tablas tablas) {
        this(tablas, new MotorBackpatching());
    }

    public Codificador(Tablas tablas, ResolvedorReferencias resolvedor) {
        this.tablas = tablas;
        this.resolvedor = resolvedor;
    }

    public ResultadoEnsamblado ensamblarPrograma(List<Instruccion> instrucciones, List<LineaFuente> fuentes)
            throws ErrorCodificacionException {

        TablaSimbolos tablaSimbolos = new TablaSimbolos();
        List<ReferenciaPendiente> referenciasSaltos = new ArrayList<>();
        List<ReferenciaDato> referenciasDatos = new ArrayList<>();

        ByteArrayOutputStream streamData = new ByteArrayOutputStream();
        List<Byte> bufferText = new ArrayList<>();
        List<ResultadoEnsamblado.LineaCodificada> listadoPreliminar = new ArrayList<>();

        String seccionActual = "TEXT";
        int offsetData = 0;
        int offsetText = 0;

        // ==================== FASE 1: ANÁLISIS, GENERACIÓN EN BÚFER Y REGISTRO DE PENDIENTES ====================
        for (Instruccion inst : instrucciones) {
            int numLinea = inst.getNumeroLinea();
            String textoOriginal = (fuentes != null && numLinea <= fuentes.size())
                    ? fuentes.get(numLinea - 1).getTexto().trim()
                    : inst.toString();

            if (inst.getDirectiva() != null) {
                String dir = inst.getDirectiva();
                if (dir.equals("SECTION") || dir.equals("SEGMENT")) {
                    String sec = inst.getOperandos().get(0).getValor().toLowerCase(Locale.ROOT);
                    if (sec.equals(".data")) seccionActual = "DATA";
                    else if (sec.equals(".text")) seccionActual = "TEXT";
                    else throw new ErrorCodificacionException(numLinea, "Sección desconocida: " + sec);
                    continue;
                }
                if (dir.equals("BITS")) {
                    long bits = parsearInmediato(inst.getOperandos().get(0).getValor(), numLinea);
                    if (bits != 32) {
                        throw new ErrorCodificacionException(numLinea, "Solo se soporta modo BITS 32.");
                    }
                    continue;
                }
            }

            if (inst.getEtiqueta() != null) {
                long dirEtiqueta = seccionActual.equals("DATA") ? offsetData : offsetText;
                tablaSimbolos.registrarDefinicion(inst.getEtiqueta(), seccionActual, dirEtiqueta, numLinea);
            }

            if (inst.getDirectiva() != null) {
                if (!"DATA".equals(seccionActual)) {
                    throw new ErrorCodificacionException(numLinea,
                            "Las directivas de reserva/datos deben ir en la sección .data");
                }
                String dir = inst.getDirectiva();
                int bytesPorElem = dir.equals("DB") ? 1 : (dir.equals("DW") ? 2 : 4);
                ByteArrayOutputStream bytesLinea = new ByteArrayOutputStream();
                for (Operando op : inst.getOperandos()) {
                    long val = parsearInmediato(op.getValor(), numLinea);
                    byte[] le = convertirALittleEndian(val, bytesPorElem);
                    bytesLinea.write(le, 0, le.length);
                    streamData.write(le, 0, le.length);
                }
                byte[] res = bytesLinea.toByteArray();
                listadoPreliminar.add(new ResultadoEnsamblado.LineaCodificada(
                        numLinea,
                        String.format("DATA:%04X", offsetData),
                        textoOriginal,
                        formatearHexadecimal(res)
                ));
                offsetData += res.length;
                continue;
            }

            if (inst.getMnemonico() != null) {
                if (!"TEXT".equals(seccionActual)) {
                    throw new ErrorCodificacionException(numLinea,
                            "Las instrucciones ejecutables deben ir en la sección .text");
                }
                byte[] codigo = codificarInstruccion(
                        inst, tablaSimbolos, offsetText, referenciasSaltos, referenciasDatos);
                for (byte b : codigo) {
                    bufferText.add(b);
                }
                listadoPreliminar.add(new ResultadoEnsamblado.LineaCodificada(
                        numLinea,
                        String.format("TEXT:%04X", offsetText),
                        textoOriginal,
                        formatearHexadecimal(codigo)
                ));
                offsetText += codigo.length;
            }
        }

        // ==================== FASE 2: RESOLUCIÓN DE REFERENCIAS (BACKPATCHING EN MEMORIA) ====================
        resolvedor.resolverReferencias(bufferText, tablaSimbolos.comoMapa(), referenciasSaltos);

        // Resolver direcciones de símbolos de datos en operandos [variable]
        for (ReferenciaDato rd : referenciasDatos) {
            Simbolo sim = tablaSimbolos.buscar(rd.simbolo);
            if (sim == null || !sim.isDefinida()) {
                throw new ErrorCodificacionException(rd.linea,
                        "Variable o símbolo no definido: '" + rd.simbolo + "'");
            }
            sim.setUsada(true);
            byte[] dirBytes = convertirALittleEndian(sim.getDireccion(), 4);
            for (int i = 0; i < 4; i++) {
                bufferText.set(rd.posEnText + i, dirBytes[i]);
            }
        }

        byte[] textFinal = new byte[bufferText.size()];
        for (int i = 0; i < bufferText.size(); i++) {
            textFinal[i] = bufferText.get(i);
        }

        List<ResultadoEnsamblado.LineaCodificada> listadoFinal = new ArrayList<>();
        for (ResultadoEnsamblado.LineaCodificada lc : listadoPreliminar) {
            if (lc.getDireccionHex().startsWith("TEXT:")) {
                int off = Integer.parseInt(lc.getDireccionHex().substring(5), 16);
                int len = lc.getCodigoHex().isEmpty() ? 0 : lc.getCodigoHex().split(" ").length;
                byte[] slice = new byte[len];
                System.arraycopy(textFinal, off, slice, 0, len);
                listadoFinal.add(new ResultadoEnsamblado.LineaCodificada(
                        lc.getNumeroLinea(), lc.getDireccionHex(), lc.getTextoFuente(), formatearHexadecimal(slice)));
            } else {
                listadoFinal.add(lc);
            }
        }

        List<String> advertencias = new ArrayList<>();
        for (String noUsada : tablaSimbolos.obtenerEtiquetasNoUsadas()) {
            advertencias.add("Advertencia: La etiqueta '" + noUsada + "' fue declarada pero nunca utilizada.");
        }

        return new ResultadoEnsamblado(
                listadoFinal,
                tablaSimbolos.comoMapa(),
                referenciasSaltos,
                advertencias,
                streamData.toByteArray(),
                textFinal
        );
    }

    public byte[] codificar(Instruccion inst) throws ErrorCodificacionException {
        return codificarInstruccion(inst, new TablaSimbolos(), 0, null, null);
    }

    private byte[] codificarInstruccion(Instruccion inst,
                                        TablaSimbolos tablaSimbolos,
                                        int offsetActual,
                                        List<ReferenciaPendiente> referenciasSaltos,
                                        List<ReferenciaDato> referenciasDatos) throws ErrorCodificacionException {
        String mnem = inst.getMnemonico().toUpperCase(Locale.ROOT);
        List<Operando> ops = inst.getOperandos();
        int linea = inst.getNumeroLinea();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        if (inst.getPrefijo() != null) {
            String pref = inst.getPrefijo();
            if (pref.equals("REP") || pref.equals("REPE") || pref.equals("REPZ")) {
                out.write(0xF3);
            } else if (pref.equals("REPNE") || pref.equals("REPNZ")) {
                out.write(0xF2);
            }
        }

        switch (mnem) {
            case "MOV":
                codificarMov(out, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "ADD":
                codificarAritmetica(out, 0x01, 0x03, 0, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "SUB":
                codificarAritmetica(out, 0x29, 0x2B, 5, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "CMP":
                codificarAritmetica(out, 0x39, 0x3B, 7, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "AND":
                codificarAritmetica(out, 0x21, 0x23, 4, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "OR":
                codificarAritmetica(out, 0x09, 0x0B, 1, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "XOR":
                codificarAritmetica(out, 0x31, 0x33, 6, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "LEA":
                codificarLea(out, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "MOVZX":
                codificarMovzx(out, ops, tablaSimbolos, offsetActual, referenciasDatos, linea);
                break;
            case "INC":
                codificarUnaria(out, 0x40, ops, linea);
                break;
            case "DEC":
                codificarUnaria(out, 0x48, ops, linea);
                break;
            case "PUSH":
                codificarPush(out, ops, linea);
                break;
            case "POP":
                codificarPop(out, ops, linea);
                break;
            case "JMP":
                codificarSalto(out, new byte[]{(byte) 0xE9}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JE":
            case "JZ":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x84}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JNE":
            case "JNZ":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x85}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JL":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x8C}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JLE":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x8E}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JG":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x8F}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "JGE":
                codificarSalto(out, new byte[]{0x0F, (byte) 0x8D}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "CALL":
                codificarSalto(out, new byte[]{(byte) 0xE8}, ops, tablaSimbolos, offsetActual, referenciasSaltos, linea);
                break;
            case "RET":
                if (!ops.isEmpty()) throw new ErrorCodificacionException(linea, "RET no lleva operandos.");
                out.write(0xC3);
                break;
            case "NOP":
                if (!ops.isEmpty()) throw new ErrorCodificacionException(linea, "NOP no lleva operandos.");
                out.write(0x90);
                break;
            case "MOVSB":
                if (!ops.isEmpty()) throw new ErrorCodificacionException(linea, "MOVSB no lleva operandos.");
                out.write(0xA4);
                break;
            case "MOVSD":
                if (!ops.isEmpty()) throw new ErrorCodificacionException(linea, "MOVSD no lleva operandos.");
                out.write(0xA5);
                break;
            default:
                throw new ErrorCodificacionException(linea,
                        "Mnemónico '" + mnem + "' no soportado por el codificador.");
        }

        return out.toByteArray();
    }

    private void codificarMov(ByteArrayOutputStream out, List<Operando> ops,
                              TablaSimbolos tablaSimbolos, int offsetActual,
                              List<ReferenciaDato> referenciasDatos, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 2) {
            throw new ErrorCodificacionException(linea, "MOV requiere 2 operandos.");
        }
        Operando dst = ops.get(0);
        Operando src = ops.get(1);

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.INMEDIATO) {
            int regId = obtenerIdReg32(dst, linea);
            long imm = parsearInmediato(src.getValor(), linea);
            out.write(0xB8 + regId);
            escribirBytes(out, convertirALittleEndian(imm, 4));
            return;
        }

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.REGISTRO) {
            int rmDst = obtenerIdReg32(dst, linea);
            int regSrc = obtenerIdReg32(src, linea);
            out.write(0x89);
            out.write(calcularModRM(0b11, regSrc, rmDst));
            return;
        }

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.MEMORIA) {
            int regDst = obtenerIdReg32(dst, linea);
            out.write(0x8B);
            emitirModRMMemoria(out, src, regDst, tablaSimbolos, offsetActual, referenciasDatos, linea);
            return;
        }

        if (dst.getTipo() == TipoOperando.MEMORIA && src.getTipo() == TipoOperando.REGISTRO) {
            int regSrc = obtenerIdReg32(src, linea);
            out.write(0x89);
            emitirModRMMemoria(out, dst, regSrc, tablaSimbolos, offsetActual, referenciasDatos, linea);
            return;
        }

        throw new ErrorCodificacionException(linea,
                "Combinación no soportada para MOV: " + dst.getTipo() + ", " + src.getTipo());
    }

    private void codificarAritmetica(ByteArrayOutputStream out, int opMR, int opRM, int extDigit,
                                     List<Operando> ops, TablaSimbolos tablaSimbolos, int offsetActual,
                                     List<ReferenciaDato> referenciasDatos, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 2) {
            throw new ErrorCodificacionException(linea, "La operación aritmética requiere 2 operandos.");
        }
        Operando dst = ops.get(0);
        Operando src = ops.get(1);

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.REGISTRO) {
            int rmDst = obtenerIdReg32(dst, linea);
            int regSrc = obtenerIdReg32(src, linea);
            out.write(opMR);
            out.write(calcularModRM(0b11, regSrc, rmDst));
            return;
        }

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.MEMORIA) {
            int regDst = obtenerIdReg32(dst, linea);
            out.write(opRM);
            emitirModRMMemoria(out, src, regDst, tablaSimbolos, offsetActual, referenciasDatos, linea);
            return;
        }

        if (dst.getTipo() == TipoOperando.REGISTRO && src.getTipo() == TipoOperando.INMEDIATO) {
            int rmDst = obtenerIdReg32(dst, linea);
            long imm = parsearInmediato(src.getValor(), linea);
            out.write(0x81);
            out.write(calcularModRM(0b11, extDigit, rmDst));
            escribirBytes(out, convertirALittleEndian(imm, 4));
            return;
        }

        throw new ErrorCodificacionException(linea,
                "Operandos no soportados en instrucción aritmética: " + dst.getTipo() + ", " + src.getTipo());
    }

    private void codificarLea(ByteArrayOutputStream out, List<Operando> ops,
                              TablaSimbolos tablaSimbolos, int offsetActual,
                              List<ReferenciaDato> referenciasDatos, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 2 || ops.get(0).getTipo() != TipoOperando.REGISTRO
                || ops.get(1).getTipo() != TipoOperando.MEMORIA) {
            throw new ErrorCodificacionException(linea, "LEA requiere formato: LEA reg32, [memoria]");
        }
        int regDst = obtenerIdReg32(ops.get(0), linea);
        out.write(0x8D);
        emitirModRMMemoria(out, ops.get(1), regDst, tablaSimbolos, offsetActual, referenciasDatos, linea);
    }

    private void codificarMovzx(ByteArrayOutputStream out, List<Operando> ops,
                                TablaSimbolos tablaSimbolos, int offsetActual,
                                List<ReferenciaDato> referenciasDatos, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 2 || ops.get(0).getTipo() != TipoOperando.REGISTRO) {
            throw new ErrorCodificacionException(linea, "MOVZX requiere registro de destino.");
        }
        int regDst = obtenerIdReg32(ops.get(0), linea);
        Operando src = ops.get(1);

        if (src.getTipo() == TipoOperando.MEMORIA && src.getTamano() == 8) {
            out.write(0x0F);
            out.write(0xB6);
            emitirModRMMemoria(out, src, regDst, tablaSimbolos, offsetActual, referenciasDatos, linea);
            return;
        }
        if (src.getTipo() == TipoOperando.REGISTRO && src.getTamano() == 8) {
            int rmSrc = tablas.obtenerIdRegistro(src.getValor());
            out.write(0x0F);
            out.write(0xB6);
            out.write(calcularModRM(0b11, regDst, rmSrc));
            return;
        }
        throw new ErrorCodificacionException(linea, "MOVZX requiere origen BYTE (r8 o byte [mem]).");
    }

    private void codificarUnaria(ByteArrayOutputStream out, int baseOpcodeReg,
                                 List<Operando> ops, int linea) throws ErrorCodificacionException {
        if (ops.size() != 1 || ops.get(0).getTipo() != TipoOperando.REGISTRO) {
            throw new ErrorCodificacionException(linea, "La instrucción unaria requiere 1 registro de 32 bits.");
        }
        int regId = obtenerIdReg32(ops.get(0), linea);
        out.write(baseOpcodeReg + regId);
    }

    private void codificarPush(ByteArrayOutputStream out, List<Operando> ops, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 1) throw new ErrorCodificacionException(linea, "PUSH requiere 1 operando.");
        Operando op = ops.get(0);
        if (op.getTipo() == TipoOperando.REGISTRO) {
            out.write(0x50 + obtenerIdReg32(op, linea));
            return;
        }
        if (op.getTipo() == TipoOperando.INMEDIATO) {
            out.write(0x68);
            escribirBytes(out, convertirALittleEndian(parsearInmediato(op.getValor(), linea), 4));
            return;
        }
        throw new ErrorCodificacionException(linea, "Operando no soportado para PUSH.");
    }

    private void codificarPop(ByteArrayOutputStream out, List<Operando> ops, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 1 || ops.get(0).getTipo() != TipoOperando.REGISTRO) {
            throw new ErrorCodificacionException(linea, "POP requiere 1 registro de 32 bits.");
        }
        out.write(0x58 + obtenerIdReg32(ops.get(0), linea));
    }

    private void codificarSalto(ByteArrayOutputStream out, byte[] opcodeBytes, List<Operando> ops,
                                TablaSimbolos tablaSimbolos, int offsetActual,
                                List<ReferenciaPendiente> referenciasSaltos, int linea)
            throws ErrorCodificacionException {
        if (ops.size() != 1 || ops.get(0).getTipo() != TipoOperando.ETIQUETA) {
            throw new ErrorCodificacionException(linea, "La instrucción de salto requiere una etiqueta destino.");
        }
        String etiquetaDestino = ops.get(0).getValor();
        escribirBytes(out, opcodeBytes);

        int posDesplazamiento = offsetActual + opcodeBytes.length;
        long dirSiguienteInstruccion = posDesplazamiento + 4L;

        // Si la etiqueta ya fue definida anteriormente (salto hacia atrás), calculamos de inmediato
        if (tablaSimbolos.existeYDefinida(etiquetaDestino)) {
            Simbolo destino = tablaSimbolos.buscar(etiquetaDestino);
            if (!"TEXT".equals(destino.getSeccion())) {
                throw new ErrorCodificacionException(linea,
                        "La etiqueta destino '" + etiquetaDestino + "' no pertenece a .text.");
            }
            destino.setUsada(true);
            long desplazamiento = destino.getDireccion() - dirSiguienteInstruccion;
            if (desplazamiento < Integer.MIN_VALUE || desplazamiento > Integer.MAX_VALUE) {
                throw new ErrorCodificacionException(linea,
                        "Desplazamiento rel32 fuera de rango hacia '" + etiquetaDestino + "'");
            }
            escribirBytes(out, convertirALittleEndian(desplazamiento, 4));
        } else {
            // Aún no definida (salto hacia adelante): reservar 0x00 y registrar en tabla de referencias cruzadas
            if (referenciasSaltos != null) {
                referenciasSaltos.add(new ReferenciaPendiente(
                        etiquetaDestino, posDesplazamiento, dirSiguienteInstruccion, 4, linea));
            }
            escribirBytes(out, new byte[4]);
        }
    }

    private void emitirModRMMemoria(ByteArrayOutputStream out, Operando mem, int regField,
                                    TablaSimbolos tablaSimbolos, int offsetActual,
                                    List<ReferenciaDato> referenciasDatos, int linea)
            throws ErrorCodificacionException {
        if (mem.getSimboloReferenciado() != null) {
            out.write(calcularModRM(0b00, regField, 0b101));
            int posDisp = offsetActual + out.size();
            Simbolo sim = tablaSimbolos.buscar(mem.getSimboloReferenciado());
            if (sim != null && sim.isDefinida()) {
                sim.setUsada(true);
                escribirBytes(out, convertirALittleEndian(sim.getDireccion(), 4));
            } else {
                if (referenciasDatos != null) {
                    referenciasDatos.add(new ReferenciaDato(posDisp, mem.getSimboloReferenciado(), linea));
                }
                escribirBytes(out, new byte[4]);
            }
            return;
        }

        String base = mem.getRegistroBase();
        int rm = tablas.obtenerIdRegistro(base);
        if (rm < 0 || rm == 4) {
            throw new ErrorCodificacionException(linea, "Registro base no soportado sin SIB: " + base);
        }

        int disp = mem.getDesplazamiento();
        if (disp == 0 && rm != 5) {
            out.write(calcularModRM(0b00, regField, rm));
        } else if (disp >= -128 && disp <= 127) {
            out.write(calcularModRM(0b01, regField, rm));
            out.write(disp & 0xFF);
        } else {
            out.write(calcularModRM(0b10, regField, rm));
            escribirBytes(out, convertirALittleEndian(disp, 4));
        }
    }

    public static byte calcularModRM(int mod, int reg, int rm) {
        return (byte) (((mod & 0x03) << 6) | ((reg & 0x07) << 3) | (rm & 0x07));
    }

    public static byte[] convertirALittleEndian(long valor, int tamBytes) {
        byte[] res = new byte[tamBytes];
        for (int i = 0; i < tamBytes; i++) {
            res[i] = (byte) ((valor >> (i * 8)) & 0xFF);
        }
        return res;
    }

    public static String formatearHexadecimal(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(String.format("%02X", bytes[i] & 0xFF));
        }
        return sb.toString();
    }

    private int obtenerIdReg32(Operando op, int linea) throws ErrorCodificacionException {
        if (op.getTamano() != 32) {
            throw new ErrorCodificacionException(linea,
                    "Se esperaba un registro de 32 bits, pero se recibió: " + op.getValor());
        }
        int id = tablas.obtenerIdRegistro(op.getValor());
        if (id < 0) {
            throw new ErrorCodificacionException(linea, "Registro desconocido: " + op.getValor());
        }
        return id;
    }

    private long parsearInmediato(String lexema, int linea) throws ErrorCodificacionException {
        try {
            String s = lexema.trim().toLowerCase(Locale.ROOT);
            boolean neg = false;
            if (s.startsWith("-")) { neg = true; s = s.substring(1); }
            else if (s.startsWith("+")) { s = s.substring(1); }

            long val;
            if (s.startsWith("0x")) val = Long.parseLong(s.substring(2), 16);
            else if (s.endsWith("h")) val = Long.parseLong(s.substring(0, s.length() - 1), 16);
            else val = Long.parseLong(s, 10);

            return neg ? -val : val;
        } catch (NumberFormatException e) {
            throw new ErrorCodificacionException(linea, "Constante numérica inválida: " + lexema);
        }
    }

    private void escribirBytes(ByteArrayOutputStream out, byte[] data) {
        out.write(data, 0, data.length);
    }
}
