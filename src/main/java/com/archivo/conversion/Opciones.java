package com.archivo.conversion;

import java.io.File;

/** Parámetros de una conversión. */
public class Opciones {
    public File carpetaSalida;          // null = misma carpeta que el original
    public int dpi = 150;               // PDF -> imagen
    public float calidadJpg = 0.9f;     // 0..1
    public boolean combinarEnUnPdf = false;
    public boolean usarLibreOffice = true;
}
