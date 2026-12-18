package com.archivo.conversion;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/** Escribe texto plano en un PDF A4 con ajuste de línea y saltos de página. */
final class EscritorPdfTexto {

    private static final float MARGEN = 50f;
    private static final float TAM = 11f;
    private static final float INTERLINEA = 14.5f;
    /** Marcador de salto de página dentro del texto. */
    static final char SALTO_PAGINA = '\f';

    private final PDDocument doc;
    private final PDFont fuente;
    private final Map<Integer, Boolean> soportado = new HashMap<>();
    private PDPageContentStream cs;
    private float y;

    private EscritorPdfTexto(PDDocument doc) throws IOException {
        this.doc = doc;
        this.fuente = cargarFuente(doc);
    }

    static void escribir(String texto, File destino) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            EscritorPdfTexto e = new EscritorPdfTexto(doc);
            e.nuevaPagina();
            String[] paginas = texto.split(String.valueOf(SALTO_PAGINA), -1);
            for (int i = 0; i < paginas.length; i++) {
                if (i > 0) e.nuevaPagina();
                for (String linea : paginas[i].split("\r\n|\r|\n", -1)) {
                    e.parrafo(linea);
                }
            }
            e.cs.close();
            doc.save(destino);
        }
    }

    /** Usa Arial/Segoe del sistema (acentos, ñ, €...) y si no, Helvetica. */
    private static PDFont cargarFuente(PDDocument doc) {
        String win = System.getenv().getOrDefault("WINDIR", "C:\\Windows");
        String[] candidatos = {
            win + "\\Fonts\\arial.ttf", win + "\\Fonts\\segoeui.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/System/Library/Fonts/Supplemental/Arial.ttf"
        };
        for (String c : candidatos) {
            File f = new File(c);
            if (f.isFile()) {
                try {
                    return PDType0Font.load(doc, f);
                } catch (IOException ignored) { }
            }
        }
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    private void nuevaPagina() throws IOException {
        if (cs != null) cs.close();
        PDPage p = new PDPage(PDRectangle.A4);
        doc.addPage(p);
        cs = new PDPageContentStream(doc, p);
        cs.setFont(fuente, TAM);
        y = p.getMediaBox().getHeight() - MARGEN;
    }

    private void parrafo(String linea) throws IOException {
        linea = limpiar(linea);
        float ancho = PDRectangle.A4.getWidth() - 2 * MARGEN;
        for (String l : ajustar(linea, ancho)) {
            if (y < MARGEN + INTERLINEA) nuevaPagina();
            y -= INTERLINEA;
            if (!l.isEmpty()) {
                cs.beginText();
                cs.newLineAtOffset(MARGEN, y);
                cs.showText(l);
                cs.endText();
            }
        }
    }

    private List<String> ajustar(String texto, float ancho) throws IOException {
        List<String> res = new ArrayList<>();
        if (texto.isEmpty()) {
            res.add("");
            return res;
        }
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split("(?<= )")) {
            String prueba = actual + palabra;
            if (medir(prueba.stripTrailing()) <= ancho) {
                actual.append(palabra);
                continue;
            }
            if (actual.length() > 0) {
                res.add(actual.toString().stripTrailing());
                actual.setLength(0);
            }
            // palabra más larga que la línea: cortarla por caracteres
            while (medir(palabra.stripTrailing()) > ancho) {
                int n = palabra.length();
                while (n > 1 && medir(palabra.substring(0, n)) > ancho) n--;
                res.add(palabra.substring(0, n));
                palabra = palabra.substring(n);
            }
            actual.append(palabra);
        }
        res.add(actual.toString().stripTrailing());
        return res;
    }

    private float medir(String s) throws IOException {
        return fuente.getStringWidth(s) / 1000f * TAM;
    }

    /** Quita caracteres que la fuente no puede dibujar. */
    private String limpiar(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(cp -> {
            if (cp == '\t') {
                sb.append("    ");
            } else if (cp < 32 || cp == 0x7F) {
                // control: se descarta
            } else if (soportado.computeIfAbsent(cp, this::puede)) {
                sb.appendCodePoint(cp);
            } else {
                sb.append('?');
            }
        });
        return sb.toString();
    }

    private boolean puede(int cp) {
        try {
            fuente.encode(new String(Character.toChars(cp)));
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }
}
