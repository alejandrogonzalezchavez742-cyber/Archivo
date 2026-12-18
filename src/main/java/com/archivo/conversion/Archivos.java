package com.archivo.conversion;

import java.io.File;

final class Archivos {
    private Archivos() {}

    static String nombreBase(File f) {
        String n = f.getName();
        int p = n.lastIndexOf('.');
        return p > 0 ? n.substring(0, p) : n;
    }

    /** Devuelve un archivo que no existe: nombre.ext, nombre (1).ext, ... */
    static File destinoLibre(File carpeta, String base, String ext) {
        File f = new File(carpeta, base + "." + ext);
        int i = 1;
        while (f.exists()) {
            f = new File(carpeta, base + " (" + i++ + ")." + ext);
        }
        return f;
    }
}
