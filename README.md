# Ensamblador IA-32 en Java

## Descripción general

Este proyecto implementa un ensamblador para un subconjunto de
instrucciones de la arquitectura IA-32. Su propósito es procesar
archivos fuente con extensión `.asm`, realizar su análisis y traducir
las instrucciones reconocidas a su representación en código máquina.

El proyecto integra las etapas de lectura del archivo fuente, análisis
léxico y sintáctico, administración de símbolos, resolución de
referencias mediante *backpatching* y codificación de instrucciones.
También incluye una suite de pruebas automatizadas para verificar el
funcionamiento de los componentes principales.

## Estructura del proyecto

La organización del código fuente se distribuye en los siguientes
paquetes:

-   `src/ensamblador/`: contiene la clase principal `Main`, desde la
    cual se inicia el proceso de ensamblado.
-   `src/ensamblador/archivos/`: contiene las clases encargadas de leer
    los archivos fuente `.asm` (`GestorArchivos`, `LineaFuente`).
-   `src/ensamblador/tablas/`: contiene el catálogo de registros,
    mnemónicos y directivas de IA-32 (`Tablas`).
-   `src/ensamblador/analizador/`: implementa el análisis léxico
    (`AnalizadorLexico`, `Token`, `TipoToken`, `ErrorLexicoException`).
-   `src/ensamblador/sintactico/`: implementa el análisis sintáctico y
    la representación de instrucciones y operandos
    (`AnalizadorSintactico`, `Instruccion`, `Operando`, `TipoOperando`,
    `ErrorSintacticoException`).
-   `src/ensamblador/simbolos/`: administra la tabla de símbolos, las
    referencias pendientes y el mecanismo de *backpatching* (`Simbolo`,
    `ReferenciaPendiente`, `TablaSimbolos`, `ResolvedorReferencias`,
    `MotorBackpatching`).
-   `src/ensamblador/codificador/`: realiza la traducción de las
    instrucciones a código máquina IA-32 y maneja la representación
    *little-endian* (`Codificador`, `ResultadoEnsamblado`,
    `ErrorCodificacionException`).
-   `src/ensamblador/pruebas/`: contiene la suite de pruebas
    automatizadas (`PruebasCompletas`).
-   `tests/`: contiene programas `.asm` utilizados para probar las
    etapas 4 y 5.

## Requisitos

Para compilar y ejecutar el proyecto se requiere:

-   Java Development Kit (JDK) instalado.
-   Acceso a los comandos `java` y `javac` desde la terminal.

La instalación puede comprobarse ejecutando:

``` bash
java -version
javac -version
```

Los comandos siguientes deben ejecutarse desde el directorio raíz del
proyecto, donde se encuentran las carpetas `src/` y `tests/`.

## Compilación

Durante la compilación se generan archivos `.class`, que se almacenan en
el directorio `out/`. Este directorio se crea antes de iniciar la
compilación. Si ya existe, no es necesario volver a crearlo.

### Windows (PowerShell)

Abra PowerShell en el directorio raíz del proyecto y ejecute:

``` powershell
# Crear el directorio de salida
New-Item -ItemType Directory -Force -Path out | Out-Null

# Obtener las rutas de todos los archivos Java del directorio src
$archivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }

# Compilar los archivos y guardar las clases generadas en out
javac -encoding UTF-8 -d out $archivos
```

### Linux / macOS (Bash)

Abra una terminal en el directorio raíz del proyecto y ejecute:

``` bash
# Crear el directorio de salida
mkdir -p out

# Compilar los archivos Java del directorio src y sus subdirectorios
javac -encoding UTF-8 -d out $(find src -name "*.java")
```

### Descripción de los parámetros de compilación

-   `javac`: invoca el compilador de Java.
-   `-encoding UTF-8`: establece la codificación de caracteres de los
    archivos fuente.
-   `-d out`: indica el directorio donde se guardarán los archivos
    `.class`.
-   En PowerShell, `Get-ChildItem` localiza los archivos `.java`;
    `-Recurse` incluye los subdirectorios y `-Filter *.java` limita la
    búsqueda a archivos Java.
-   En Bash, `find src -name "*.java"` localiza los archivos Java dentro
    de `src/` y sus subdirectorios.

Si la compilación finaliza sin mostrar errores, las clases se habrán
generado en `out/`. Cada vez que se modifique algún archivo `.java`,
será necesario volver a compilar antes de ejecutar el programa o las
pruebas.

## Ejecución de las pruebas automatizadas

Una vez compilado el proyecto, la suite de pruebas puede ejecutarse con
el siguiente comando:

``` bash
java -cp out ensamblador.pruebas.PruebasCompletas
```

En este comando:

-   `java` inicia la ejecución de la aplicación.
-   `-cp out` establece `out/` como la ubicación de las clases
    compiladas.
-   `ensamblador.pruebas.PruebasCompletas` identifica el paquete y la
    clase que contienen las pruebas automatizadas.

La suite verifica distintos aspectos del ensamblador:

1.  Codificación de instrucciones base, uso de ModR/M y representación
    *little-endian*.
2.  Manejo de saltos hacia adelante y resolución de etiquetas mediante
    *backpatching*.
3.  Manejo de saltos hacia atrás, múltiples saltos y saltos
    condicionales.
4.  Detección de errores, como etiquetas duplicadas o inexistentes,
    desplazamientos fuera de rango y errores léxicos o sintácticos.

Al finalizar, se muestra el número de pruebas correctas y fallidas. En
la ejecución realizada para la verificación del proyecto se obtuvo un
resultado de **16 pruebas correctas de 16**.

## Ensamblado de un archivo fuente

Para procesar un archivo `.asm` y generar un archivo binario, se utiliza
la clase principal `Main`. Por ejemplo:

``` bash
java -cp out ensamblador.Main tests/prueba_backpatching_etapa5.asm salida.bin
```

Los elementos del comando corresponden a:

-   `java -cp out`: inicia Java y utiliza las clases compiladas
    almacenadas en `out/`.
-   `ensamblador.Main`: identifica la clase principal del ensamblador.
-   `tests/prueba_backpatching_etapa5.asm`: especifica el archivo fuente
    que se procesará.
-   `salida.bin`: establece el nombre del archivo binario que se
    generará.

Durante el proceso se presenta información del ensamblado, incluyendo
las instrucciones y sus direcciones, la traducción a código máquina en
hexadecimal, la tabla de símbolos, las referencias pendientes y las
advertencias detectadas.

El nombre del archivo binario se proporciona como segundo argumento. Si
se omite, el programa puede mostrar el resultado del ensamblado en la
terminal, pero no se especifica un archivo para guardar la salida
binaria.

También pueden utilizarse otros archivos de prueba incluidos en
`tests/`, por ejemplo:

-   `prueba_consigna_etapa4.asm`
-   `programa_completo_etapa5.asm`
-   `prueba_error_etiqueta_duplicada.asm`
-   `prueba_error_etiqueta_inexistente.asm`

Para procesar otro archivo, basta con sustituir la ruta del archivo
fuente en el comando. Por ejemplo:

``` bash
java -cp out ensamblador.Main tests/programa_completo_etapa5.asm programa_completo.bin
```

## Consulta del archivo binario

El archivo `salida.bin` contiene los bytes de código máquina generados
durante el ensamblado. Para inspeccionar su contenido en formato
hexadecimal se puede utilizar el siguiente comando, según el sistema
operativo.

**Windows (PowerShell):**

``` powershell
Format-Hex .\salida.bin
```

**Linux / macOS:**

``` bash
xxd salida.bin
```

La visualización hexadecimal permite revisar los bytes producidos por el
codificador. El archivo `.bin` corresponde a la salida binaria del
ensamblador; su generación no implica, por sí sola, que se trate de un
ejecutable de Windows.

## Secuencia de ejecución en Windows (PowerShell)

Como referencia, la siguiente secuencia reúne los comandos necesarios
para compilar el proyecto, ejecutar las pruebas y ensamblar un archivo
de ejemplo. Debe ejecutarse desde el directorio raíz del proyecto:

``` powershell
# Crear el directorio de salida
New-Item -ItemType Directory -Force -Path out | Out-Null

# Localizar los archivos fuente
$archivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }

# Compilar el proyecto
javac -encoding UTF-8 -d out $archivos

# Ejecutar las pruebas automatizadas
java -cp out ensamblador.pruebas.PruebasCompletas

# Ensamblar un archivo de prueba y generar salida.bin
java -cp out ensamblador.Main tests/prueba_backpatching_etapa5.asm salida.bin

# Consultar el contenido del archivo binario
Format-Hex .\salida.bin
```

Si el directorio `out/` ya existe y contiene las clases correspondientes
a la versión actual del código, no es necesario repetir la compilación
para volver a ejecutar las pruebas o procesar otro archivo `.asm`.

## Consideraciones

-   Los comandos deben ejecutarse desde el directorio raíz del proyecto
    para que las rutas `src/` y `tests/` se resuelvan correctamente.
-   Es importante utilizar los comandos correspondientes a la terminal y
    al sistema operativo. La sintaxis de PowerShell no debe ejecutarse
    directamente en CMD o Bash.
-   Si ocurre un error durante la compilación, debe corregirse antes de
    ejecutar las pruebas o el ensamblador.
-   Una advertencia, como la declaración de una etiqueta que no se
    utiliza, no necesariamente representa un fallo del ensamblado. Se
    debe revisar el mensaje mostrado por el programa.
