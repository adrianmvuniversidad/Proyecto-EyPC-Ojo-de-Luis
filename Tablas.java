package ensamblador.tablas;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Catálogo de registros IA-32 (32, 16, 8 bits y segmentos), códigos numéricos de 3 bits,
 * mnemónicos y directivas soportadas.
 */
public class Tablas {
    private final Map<String, Integer> registros32;
    private final Map<String, Integer> registros16;
    private final Map<String, Integer> registros8;
    private final Map<String, Integer> registrosSegmento;
    private final Set<String> mnemonicos;
    private final Set<String> directivas;

    public Tablas() {
        Map<String, Integer> r32 = new HashMap<>();
        r32.put("EAX", 0); r32.put("ECX", 1); r32.put("EDX", 2); r32.put("EBX", 3);
        r32.put("ESP", 4); r32.put("EBP", 5); r32.put("ESI", 6); r32.put("EDI", 7);
        this.registros32 = Collections.unmodifiableMap(r32);

        Map<String, Integer> r16 = new HashMap<>();
        r16.put("AX", 0); r16.put("CX", 1); r16.put("DX", 2); r16.put("BX", 3);
        r16.put("SP", 4); r16.put("BP", 5); r16.put("SI", 6); r16.put("DI", 7);
        this.registros16 = Collections.unmodifiableMap(r16);

        Map<String, Integer> r8 = new HashMap<>();
        r8.put("AL", 0); r8.put("CL", 1); r8.put("DL", 2); r8.put("BL", 3);
        r8.put("AH", 4); r8.put("CH", 5); r8.put("DH", 6); r8.put("BH", 7);
        this.registros8 = Collections.unmodifiableMap(r8);

        Map<String, Integer> rSeg = new HashMap<>();
        rSeg.put("ES", 0); rSeg.put("CS", 1); rSeg.put("SS", 2);
        rSeg.put("DS", 3); rSeg.put("FS", 4); rSeg.put("GS", 5);
        this.registrosSegmento = Collections.unmodifiableMap(rSeg);

        Set<String> mnems = new HashSet<>();
        Collections.addAll(mnems,
            "MOV", "MOVZX", "MOVSX", "LEA",
            "ADD", "SUB", "INC", "DEC", "CMP",
            "AND", "OR", "XOR", "NOT",
            "PUSH", "POP",
            "JMP", "JE", "JZ", "JNE", "JNZ", "JG", "JGE", "JL", "JLE",
            "CALL", "RET", "NOP",
            "REP", "REPE", "REPZ", "REPNE", "REPNZ",
            "MOVSB", "MOVSW", "MOVSD", "STOSB", "STOSD"
        );
        this.mnemonicos = Collections.unmodifiableSet(mnems);

        Set<String> dirs = new HashSet<>();
        Collections.addAll(dirs,
            "BITS", "SECTION", "SEGMENT", "GLOBAL", "EXTERN",
            "DB", "DW", "DD", "DQ", "RESB", "RESW", "RESD", "EQU"
        );
        this.directivas = Collections.unmodifiableSet(dirs);
    }

    public boolean esRegistro(String lexema) {
        if (lexema == null) return false;
        String u = lexema.toUpperCase(Locale.ROOT);
        return registros32.containsKey(u) || registros16.containsKey(u)
                || registros8.containsKey(u) || registrosSegmento.containsKey(u);
    }

    public int obtenerIdRegistro(String lexema) {
        if (lexema == null) return -1;
        String u = lexema.toUpperCase(Locale.ROOT);
        if (registros32.containsKey(u)) return registros32.get(u);
        if (registros16.containsKey(u)) return registros16.get(u);
        if (registros8.containsKey(u)) return registros8.get(u);
        if (registrosSegmento.containsKey(u)) return registrosSegmento.get(u);
        return -1;
    }

    public boolean esMnemonico(String lexema) {
        return lexema != null && mnemonicos.contains(lexema.toUpperCase(Locale.ROOT));
    }

    public boolean esDirectiva(String lexema) {
        return lexema != null && directivas.contains(lexema.toUpperCase(Locale.ROOT));
    }
}
