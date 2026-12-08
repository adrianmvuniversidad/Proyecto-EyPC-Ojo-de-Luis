# Ensamblador IA-32 en Java (Etapas 3, 4 y 5)

## Estructura del Proyecto
- `src/ensamblador/archivos/`: Lectura de archivos fuente `.asm` (`GestorArchivos`, `LineaFuente`).
- `src/ensamblador/tablas/`: Catálogo de registros, mnemónicos y directivas IA-32 (`Tablas`).
- `src/ensamblador/analizador/`: Análisis léxico estricto (`AnalizadorLexico`, `Token`, `TipoToken`, `ErrorLexicoException`).
- `src/ensamblador/sintactico/`: Análisis sintáctico (`AnalizadorSintactico`, `Instruccion`, `Operando`, `TipoOperando`, `ErrorSintacticoException`).
- `src/ensamblador/simbolos/`: Tabla de símbolos, tabla de referencias pendientes y motor de *backpatching* (`Simbolo`, `ReferenciaPendiente`, `TablaSimbolos`, `ResolvedorReferencias`, `MotorBackpatching`).
- `src/ensamblador/codificador/`: Traducción a código máquina IA-32 en *little-endian* (`Codificador`, `ResultadoEnsamblado`, `ErrorCodificacionException`).
- `src/ensamblador/pruebas/`: Pruebas automatizadas (`PruebasCompletas`).
- `tests/`: Programas `.asm` de prueba para las etapas 4 y 5.

## Compilación y Ejecución
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")

# Ejecutar pruebas automatizadas
java -cp out ensamblador.pruebas.PruebasCompletas

# Ensamblar un archivo .asm y generar binario
java -cp out ensamblador.Main tests/prueba_backpatching_etapa5.asm salida.bin
```
