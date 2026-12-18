package com.archivo.conversion;

import java.io.File;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** Formatos que maneja la aplicación y a qué se puede convertir cada uno. */
public enum Formato {
    PNG("png", Tipo.IMAGEN),
    JPG("jpg", Tipo.IMAGEN),
    BMP("bmp", Tipo.IMAGEN),
    GIF("gif", Tipo.IMAGEN),
    TIFF("tiff", Tipo.IMAGEN),
    WEBP("webp", Tipo.IMAGEN),
    PDF("pdf", Tipo.DOCUMENTO),
    DOCX("docx", Tipo.DOCUMENTO),
    DOC("doc", Tipo.DOCUMENTO),
    TXT("txt", Tipo.TEXTO),
    MD("md", Tipo.TEXTO),
    XLSX("xlsx", Tipo.HOJA),
    XLS("xls", Tipo.HOJA),
    CSV("csv", Tipo.HOJA),
    // Solo convertibles a PDF si LibreOffice está instalado
    PPTX("pptx", Tipo.OFFICE),
    PPT("ppt", Tipo.OFFICE),
    ODT("odt", Tipo.OFFICE),
    ODS("ods", Tipo.OFFICE),
    ODP("odp", Tipo.OFFICE),
    RTF("rtf", Tipo.OFFICE);

    public enum Tipo { IMAGEN, DOCUMENTO, TEXTO, HOJA, OFFICE }

    public final String extension;
    public final Tipo tipo;

    Formato(String extension, Tipo tipo) {
        this.extension = extension;
        this.tipo = tipo;
    }

    public static Formato de(File f) {
        String n = f.getName().toLowerCase(Locale.ROOT);
        int p = n.lastIndexOf('.');
        if (p < 0) return null;
        String ext = n.substring(p + 1);
        switch (ext) {
            case "jpeg": return JPG;
            case "tif": return TIFF;
            case "markdown": return MD;
        }
        for (Formato fo : values()) {
            if (fo.extension.equals(ext)) return fo;
        }
        return null;
    }

    /** Formatos de salida posibles para este formato de entrada. */
    public Set<Formato> destinos(boolean hayLibreOffice) {
        Set<Formato> s;
        switch (tipo) {
            case IMAGEN -> s = EnumSet.of(PNG, JPG, BMP, GIF, TIFF, PDF, DOCX);
            case DOCUMENTO -> s = this == PDF
                    ? EnumSet.of(PNG, JPG, TIFF, TXT, DOCX)
                    : EnumSet.of(PDF, TXT, DOCX, PNG, JPG);
            case TEXTO -> s = EnumSet.of(PDF, DOCX, TXT, PNG, JPG);
            case HOJA -> s = EnumSet.of(CSV, PDF, XLSX, DOCX, PNG, JPG);
            default -> s = hayLibreOffice ? EnumSet.of(PDF, PNG, JPG) : EnumSet.noneOf(Formato.class);
        }
        s.remove(this);
        if (this == DOC) s.add(DOCX);
        return s;
    }

    /** Nombre amigable para mostrar en la interfaz. */
    public String etiqueta() {
        return switch (this) {
            case DOCX -> "Word";
            case XLSX -> "Excel";
            case TXT -> "Texto";
            default -> toString();
        };
    }

    @Override
    public String toString() {
        return extension.toUpperCase(Locale.ROOT);
    }
}
