package ensamblador.pruebas;

import ensamblador.analizador.AnalizadorLexico;
import ensamblador.analizador.ErrorLexicoException;
import ensamblador.analizador.Token;
import ensamblador.archivos.GestorArchivos;
import ensamblador.archivos.LineaFuente;
import ensamblador.codificador.Codificador;
import ensamblador.codificador.ErrorCodificacionException;
import ensamblador.codificador.ResultadoEnsamblado;
import ensamblador.simbolos.MotorBackpatching;
import ensamblador.simbolos.ReferenciaPendiente;
import ensamblador.simbolos.Simbolo;
import ensamblador.sintactico.AnalizadorSintactico;
import ensamblador.sintactico.ErrorSintacticoException;
import ensamblador.sintactico.Instruccion;
import ensamblador.tablas.Tablas;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Suite integral de pruebas que valida las Etapas 3, 4 y 5 (Backpatching).
 */
public class PruebasCompletas {
    private static final Tablas TABLAS = new Tablas();
    private static final AnalizadorLexico LEXICO = new AnalizadorLexico(TABLAS);
    private static final AnalizadorSintactico PARSER = new AnalizadorSintactico();
    private static final Codificador CODIFICADOR = new Codificador(TABLAS);

    private static int total = 0;
    private static int fallos = 0;

    public static void main(String[] args) throws Exception {
        pruebasEtapa4Consigna();
        pruebasEtapa5EjemploOficial();
        pruebasEtapa5SaltosAtrasYMultiples();
        pruebasEtapa5ErroresYAdvertencias();

        System.out.println("\nResultado final: " + (total - fallos) + " de " + total + " pruebas correctas.");
        if (fallos > 0) System.exit(1);
    }

    private static void pruebasEtapa4Consigna() {
        System.out.println("== 1. Etapa 4: Instrucciones base, ModR/M y little-endian ==");
        verificarHex("MOV EAX, 10", "MOV EAX, 10", "B8 0A 00 00 00");
        verificarHex("MOV EBX, 20", "MOV EBX, 20", "BB 14 00 00 00");
        verificarHex("ADD EAX, EBX", "ADD EAX, EBX", "01 D8");
        verificarHex("SUB EAX, EBX", "SUB EAX, EBX", "29 D8");
    }

    private static void pruebasEtapa5EjemploOficial() throws Exception {
        System.out.println("== 2. Etapa 5: Ejemplo oficial de la consigna (salto adelante + etiquetas sin usar) ==");
        String asm = String.join("\n",
            "BITS 32",
            "INICIO:",
            "MOV EAX, 0",
            "JMP FIN",
            "MOV EAX, 10",
            "ADD EAX, 5",
            "FIN:",
            "MOV EBX, EAX"
        );
        ResultadoEnsamblado res = ensamblarTexto(asm);
        // MOV EAX, 0 (5B) + JMP FIN (5B: E9 0B 00 00 00) + MOV EAX, 10 (5B) + ADD EAX, 5 (6B) + MOV EBX, EAX (2B)
        // FIN está en 5 + 5 + 5 + 6 = 21. Siguiente a JMP FIN es 10. Desplazamiento = 21 - 10 = 11 (0x0B).
        String esperadoHex = "B8 00 00 00 00 E9 0B 00 00 00 B8 0A 00 00 00 81 C0 05 00 00 00 89 C3";
        String realHex = Codificador.formatearHexadecimal(res.getBytesText());
        comprobar("Código máquina exacto tras backpatching", esperadoHex.equals(realHex),
                "esperado='" + esperadoHex + "' fue='" + realHex + "'");
        comprobar("Etiqueta INICIO registrada en dir 0", res.getTablaSimbolos().get("INICIO").getDireccion() == 0, "");
        comprobar("Etiqueta FIN registrada en dir 21 y marcada usada",
                res.getTablaSimbolos().get("FIN").getDireccion() == 21
                        && res.getTablaSimbolos().get("FIN").isUsada(), "");
        comprobar("Referencia pendiente resuelta",
                res.getReferencias().size() == 1 && res.getReferencias().get(0).isResuelta(), "");
        comprobar("Advertencia generada por etiqueta INICIO sin usar",
                res.getAdvertencias().size() == 1 && res.getAdvertencias().get(0).contains("INICIO"), "");
    }

    private static void pruebasEtapa5SaltosAtrasYMultiples() throws Exception {
        System.out.println("== 3. Etapa 5: Saltos hacia atrás (negativos), múltiples saltos y condicionales ==");
        String asm = String.join("\n",
            "BITS 32",
            "MOV EAX, 0",
            "CICLO:",
            "ADD EAX, 1",
            "CMP EAX, 3",
            "JE SALIDA",
            "JL CICLO",
            "SALIDA:",
            "JMP FIN",
            "FIN:",
            "RET"
        );
        ResultadoEnsamblado res = ensamblarTexto(asm);
        comprobar("CICLO marcada usada por salto hacia atrás",
                res.getTablaSimbolos().get("CICLO").isUsada(), "");
        comprobar("SALIDA y FIN resueltas correctamente",
                res.getTablaSimbolos().get("SALIDA").isUsada()
                        && res.getTablaSimbolos().get("FIN").isUsada(), "");
    }

    private static void pruebasEtapa5ErroresYAdvertencias() throws Exception {
        System.out.println("== 4. Etapa 5: Detección de errores (duplicados, no definidos, rango, léxico/sintáctico) ==");

        // Etiqueta inexistente
        verificarErrorCodificacion("Etiqueta inexistente lanza error",
                "BITS 32\nJMP NO_EXISTE");

        // Etiqueta duplicada
        verificarErrorCodificacion("Etiqueta duplicada lanza error",
                "BITS 32\nDUP:\nNOP\nDUP:\nRET");

        // Rango rel8 en MotorBackpatching
        boolean rangoFallo = false;
        try {
            MotorBackpatching motor = new MotorBackpatching();
            List<Byte> buf = new ArrayList<>(Arrays.asList((byte) 0xEB, (byte) 0x00));
            Map<String, Simbolo> syms = new LinkedHashMap<>();
            syms.put("LEJOS", new Simbolo("LEJOS", 300, true));
            List<ReferenciaPendiente> refs = List.of(
                    new ReferenciaPendiente("LEJOS", 1, 2, 1, 1));
            motor.resolverReferencias(buf, syms, refs);
        } catch (ErrorCodificacionException e) {
            rangoFallo = true;
        }
        comprobar("Desplazamiento rel8 fuera de rango [-128, 127] detectado", rangoFallo, "");

        // Léxico y sintáctico
        boolean lexFallo = false;
        try { LEXICO.tokenizarLinea("MOV EAX, @", 1); } catch (ErrorLexicoException e) { lexFallo = true; }
        comprobar("Error léxico aborta", lexFallo, "");

        boolean sinFallo = false;
        try { PARSER.analizarLinea(LEXICO.tokenizarLinea("ADD EAX,", 1)); }
        catch (ErrorSintacticoException e) { sinFallo = true; }
        comprobar("Error sintáctico aborta", sinFallo, "");
    }

    private static ResultadoEnsamblado ensamblarTexto(String asm) throws Exception {
        List<LineaFuente> lineas = GestorArchivos.leerLineas(new StringReader(asm));
        List<Instruccion> insts = PARSER.analizarTodo(LEXICO.tokenizar(lineas));
        return CODIFICADOR.ensamblarPrograma(insts, lineas);
    }

    private static void verificarHex(String caso, String linea, String esperado) {
        try {
            List<Token> tokens = LEXICO.tokenizarLinea(linea, 1);
            Instruccion inst = PARSER.analizarLinea(tokens);
            String real = Codificador.formatearHexadecimal(CODIFICADOR.codificar(inst));
            comprobar(caso, esperado.equals(real), "esperado='" + esperado + "' fue='" + real + "'");
        } catch (Exception e) {
            comprobar(caso, false, "Excepción: " + e.getMessage());
        }
    }

    private static void verificarErrorCodificacion(String caso, String asm) {
        boolean fallo = false;
        try {
            ensamblarTexto(asm);
        } catch (ErrorCodificacionException e) {
            fallo = true;
        } catch (Exception ignored) {}
        comprobar(caso, fallo, "No lanzó ErrorCodificacionException");
    }

    private static void comprobar(String caso, boolean ok, String detalle) {
        total++;
        if (ok) {
            System.out.println("  [OK] " + caso);
        } else {
            fallos++;
            System.out.println("  [FALLA] " + caso + " -> " + detalle);
        }
    }
}
