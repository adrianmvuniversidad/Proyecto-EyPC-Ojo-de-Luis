package ensamblador.archivos;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee archivos fuente .asm en UTF-8 conservando todas las líneas (incluidas vacías) y su número de línea.
 */
public class GestorArchivos {

    public static List<LineaFuente> leerArchivoFuente(String rutaArchivo) throws IOException {
        try (Reader reader = new InputStreamReader(new FileInputStream(rutaArchivo), StandardCharsets.UTF_8)) {
            return leerLineas(reader);
        }
    }

    public static List<LineaFuente> leerLineas(Reader reader) throws IOException {
        List<LineaFuente> lineas = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(reader)) {
            String linea;
            int numLinea = 1;
            while ((linea = br.readLine()) != null) {
                if (numLinea == 1 && linea.startsWith("\uFEFF")) {
                    linea = linea.substring(1);
                }
                lineas.add(new LineaFuente(numLinea, linea));
                numLinea++;
            }
        }
        return lineas;
    }
}
