package ensamblador;

import ensamblador.analizador.AnalizadorLexico;
import ensamblador.analizador.ErrorLexicoException;
import ensamblador.analizador.Token;
import ensamblador.archivos.GestorArchivos;
import ensamblador.archivos.LineaFuente;
import ensamblador.codificador.Codificador;
import ensamblador.codificador.ErrorCodificacionException;
import ensamblador.codificador.ResultadoEnsamblado;
import ensamblador.simbolos.ReferenciaPendiente;
import ensamblador.simbolos.Simbolo;
import ensamblador.sintactico.AnalizadorSintactico;
import ensamblador.sintactico.ErrorSintacticoException;
import ensamblador.sintactico.Instruccion;
import ensamblador.tablas.Tablas;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * Punto de entrada del Ensamblador IA-32 completo (Etapas 3, 4 y 5).
 */
public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso: java -cp out ensamblador.Main <archivo.asm> [salida.bin]");
            System.exit(1);
        }

        String archivoEntrada = args[0];
        String archivoSalida = args.length >= 2 ? args[1] : null;

        try {
            // 1. Lectura del archivo fuente
            List<LineaFuente> lineas = GestorArchivos.leerArchivoFuente(archivoEntrada);

            // 2. Análisis Léxico estricto
            Tablas tablas = new Tablas();
            AnalizadorLexico lexico = new AnalizadorLexico(tablas);
            List<List<Token>> tokensPorLinea = lexico.tokenizar(lineas);

            // 3. Análisis Sintáctico
            AnalizadorSintactico sintactico = new AnalizadorSintactico();
            List<Instruccion> instrucciones = sintactico.analizarTodo(tokensPorLinea);

            // 4. Codificación IA-32 + Backpatching (Etapa 5)
            Codificador codificador = new Codificador(tablas);
            ResultadoEnsamblado resultado = codificador.ensamblarPrograma(instrucciones, lineas);

            // 5. Listado de código máquina
            System.out.println("=== ENSAMBLADO EXITOSO: " + archivoEntrada + " ===\n");
            System.out.printf("%-6s | %-10s | %-28s | %s%n", "Línea", "Dirección", "Código Fuente", "Código Máquina (Hex)");
            System.out.println("--------------------------------------------------------------------------------");
            for (ResultadoEnsamblado.LineaCodificada lc : resultado.getLineas()) {
                System.out.printf("%-6d | %-10s | %-28s | %s%n",
                        lc.getNumeroLinea(),
                        lc.getDireccionHex(),
                        lc.getTextoFuente(),
                        lc.getCodigoHex());
            }

            // 6. Tabla de Símbolos
            if (!resultado.getTablaSimbolos().isEmpty()) {
                System.out.println("\n=== TABLA DE SÍMBOLOS ===");
                for (Simbolo s : resultado.getTablaSimbolos().values()) {
                    System.out.println("  " + s);
                }
            }

            // 7. Tabla de Referencias Cruzadas (Backpatching)
            if (!resultado.getReferencias().isEmpty()) {
                System.out.println("\n=== TABLA DE REFERENCIAS PENDIENTES (BACKPATCHING) ===");
                for (ReferenciaPendiente ref : resultado.getReferencias()) {
                    System.out.println("  " + ref);
                }
            }

            // 8. Advertencias (etiquetas declaradas y no usadas)
            if (!resultado.getAdvertencias().isEmpty()) {
                System.out.println("\n=== ADVERTENCIAS ===");
                for (String adv : resultado.getAdvertencias()) {
                    System.out.println("  " + adv);
                }
            }

            // 9. Exportar archivo binario si se solicitó
            if (archivoSalida != null) {
                try (FileOutputStream fos = new FileOutputStream(archivoSalida)) {
                    fos.write(resultado.getBytesData());
                    fos.write(resultado.getBytesText());
                }
                System.out.println("\nArchivo binario generado: " + archivoSalida);
            }

        } catch (FileNotFoundException e) {
            System.err.println("[ERROR DE ARCHIVO] No se encontró el archivo: " + archivoEntrada);
            System.exit(2);
        } catch (IOException e) {
            System.err.println("[ERROR DE LECTURA] " + e.getMessage());
            System.exit(3);
        } catch (ErrorLexicoException e) {
            System.err.println("[ABORTADO - ERROR LÉXICO] " + e.getMessage());
            System.exit(4);
        } catch (ErrorSintacticoException e) {
            System.err.println("[ABORTADO - ERROR SINTÁCTICO] " + e.getMessage());
            System.exit(5);
        } catch (ErrorCodificacionException e) {
            System.err.println("[ABORTADO - ERROR DE CODIFICACIÓN] " + e.getMessage());
            System.exit(6);
        }
    }
}
