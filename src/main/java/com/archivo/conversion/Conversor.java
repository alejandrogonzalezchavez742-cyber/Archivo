package com.archivo.conversion;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.Document;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFRun;

/** Motor de conversión entre imágenes, documentos y hojas de cálculo. */
public class Conversor {

    private final Consumer<String> log;

    public Conversor(Consumer<String> log) {
        this.log = log != null ? log : s -> { };
    }

    public static boolean hayLibreOffice() {
        return LibreOffice.ruta() != null;
    }

    // ------------------------------------------------------------------ API

    /** Convierte un archivo; devuelve los archivos generados. */
    public List<File> convertir(File entrada, Formato destino, Opciones op) throws Exception {
        Formato origen = Formato.de(entrada);
        if (origen == null) throw new IOException("Formato no reconocido: " + entrada.getName());
        if (!origen.destinos(hayLibreOffice() && op.usarLibreOffice).contains(destino)) {
            throw new IOException(origen + " → " + destino + " no está soportado");
        }
        File carpeta = op.carpetaSalida != null ? op.carpetaSalida : entrada.getAbsoluteFile().getParentFile();
        String base = Archivos.nombreBase(entrada);
        List<File> salida = new ArrayList<>();

        // Documento/texto/hoja -> PNG/JPG: se genera un PDF temporal y se renderiza
        if ((destino == Formato.PNG || destino == Formato.JPG)
                && origen.tipo != Formato.Tipo.IMAGEN && origen != Formato.PDF) {
            File tmpDir = Files.createTempDirectory("archivo").toFile();
            try {
                Opciones t = copiar(op);
                t.carpetaSalida = tmpDir;
                File pdf = convertir(entrada, Formato.PDF, t).get(0);
                return desdePdf(pdf, destino, carpeta, base, op);
            } finally {
                borrarDir(tmpDir);
            }
        }

        switch (origen.tipo) {
            case IMAGEN -> {
                File f = Archivos.destinoLibre(carpeta, base, destino.extension);
                if (destino == Formato.PDF) imagenesAPdf(List.of(entrada), f, op);
                else if (destino == Formato.DOCX) imagenADocx(leerImagen(entrada), f);
                else escribirImagen(leerImagen(entrada), destino, f, op);
                salida.add(f);
            }
            case DOCUMENTO -> {
                if (origen == Formato.PDF) salida.addAll(desdePdf(entrada, destino, carpeta, base, op));
                else salida.add(desdeWord(entrada, origen, destino, carpeta, base, op));
            }
            case TEXTO -> {
                File f = Archivos.destinoLibre(carpeta, base, destino.extension);
                escribirTexto(leerTexto(entrada), destino, f);
                salida.add(f);
            }
            case HOJA -> salida.addAll(desdeHoja(entrada, origen, destino, carpeta, base, op));
            case OFFICE -> salida.add(LibreOffice.convertir(entrada, "pdf", carpeta, base));
        }
        return salida;
    }

    /** Convierte varios archivos a PDF y los une en uno solo. */
    public File combinarEnPdf(List<File> entradas, File destino, Opciones op) throws Exception {
        File tmpDir = Files.createTempDirectory("archivo").toFile();
        try {
            PDFMergerUtility merger = new PDFMergerUtility();
            merger.setDestinationFileName(destino.getAbsolutePath());
            Opciones tmpOp = copiar(op);
            tmpOp.carpetaSalida = tmpDir;
            for (File e : entradas) {
                Formato fo = Formato.de(e);
                if (fo == Formato.PDF) {
                    merger.addSource(e);
                } else {
                    log.accept("  preparando " + e.getName());
                    for (File parcial : convertir(e, Formato.PDF, tmpOp)) merger.addSource(parcial);
                }
            }
            merger.mergeDocuments(IOUtils.createMemoryOnlyStreamCache());
            return destino;
        } finally {
            File[] tmps = tmpDir.listFiles();
            if (tmps != null) for (File t : tmps) t.delete();
            tmpDir.delete();
        }
    }

    // ------------------------------------------------------------- imágenes

    static BufferedImage leerImagen(File f) throws IOException {
        BufferedImage img = ImageIO.read(f);
        if (img == null) throw new IOException("No se pudo leer la imagen " + f.getName());
        return img;
    }

    private static BufferedImage sinTransparencia(BufferedImage img) {
        if (!img.getColorModel().hasAlpha() && img.getType() == BufferedImage.TYPE_INT_RGB) return img;
        BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return rgb;
    }

    static void escribirImagen(BufferedImage img, Formato fmt, File destino, Opciones op) throws IOException {
        switch (fmt) {
            case JPG -> escribirJpg(sinTransparencia(img), destino, op.calidadJpg);
            case BMP -> ImageIO.write(sinTransparencia(img), "bmp", destino);
            case GIF, PNG, TIFF -> {
                if (!ImageIO.write(img, fmt.extension, destino)
                        && !ImageIO.write(sinTransparencia(img), fmt.extension, destino)) {
                    throw new IOException("No hay escritor para " + fmt);
                }
            }
            default -> throw new IOException("No se puede escribir imagen " + fmt);
        }
    }

    private static void escribirJpg(BufferedImage img, File destino, float calidad) throws IOException {
        ImageWriter w = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam p = w.getDefaultWriteParam();
        p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        p.setCompressionQuality(Math.max(0.05f, Math.min(1f, calidad)));
        Files.deleteIfExists(destino.toPath());
        try (ImageOutputStream out = ImageIO.createImageOutputStream(destino)) {
            w.setOutput(out);
            w.write(null, new IIOImage(img, null, null), p);
        } finally {
            w.dispose();
        }
    }

    private void imagenesAPdf(List<File> imagenes, File destino, Opciones op) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            for (File f : imagenes) {
                PDImageXObject x;
                if (Formato.de(f) == Formato.JPG) {
                    try (InputStream in = new FileInputStream(f)) {
                        x = JPEGFactory.createFromStream(doc, in);
                    }
                } else {
                    x = LosslessFactory.createFromImage(doc, leerImagen(f));
                }
                // 96 ppp -> puntos PDF (72 por pulgada)
                float w = x.getWidth() * 72f / 96f, h = x.getHeight() * 72f / 96f;
                PDPage page = new PDPage(new PDRectangle(w, h));
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(x, 0, 0, w, h);
                }
            }
            doc.save(destino);
        }
    }

    // ------------------------------------------------------------------ PDF

    private List<File> desdePdf(File pdf, Formato destino, File carpeta, String base, Opciones op) throws IOException {
        List<File> res = new ArrayList<>();
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            int n = doc.getNumberOfPages();
            switch (destino) {
                case PNG, JPG -> {
                    PDFRenderer r = new PDFRenderer(doc);
                    ImageType tipo = destino == Formato.PNG ? ImageType.ARGB : ImageType.RGB;
                    for (int i = 0; i < n; i++) {
                        log.accept("  página " + (i + 1) + "/" + n);
                        BufferedImage img = r.renderImageWithDPI(i, op.dpi, tipo);
                        String nombre = n == 1 ? base : base + "_p" + (i + 1);
                        File f = Archivos.destinoLibre(carpeta, nombre, destino.extension);
                        escribirImagen(img, destino, f, op);
                        res.add(f);
                    }
                }
                case TIFF -> { // TIFF multipágina
                    File f = Archivos.destinoLibre(carpeta, base, "tiff");
                    PDFRenderer r = new PDFRenderer(doc);
                    ImageWriter w = ImageIO.getImageWritersByFormatName("tiff").next();
                    try (ImageOutputStream out = ImageIO.createImageOutputStream(f)) {
                        w.setOutput(out);
                        w.prepareWriteSequence(null);
                        for (int i = 0; i < n; i++) {
                            log.accept("  página " + (i + 1) + "/" + n);
                            w.writeToSequence(new IIOImage(r.renderImageWithDPI(i, op.dpi, ImageType.RGB), null, null), null);
                        }
                        w.endWriteSequence();
                    } finally {
                        w.dispose();
                    }
                    res.add(f);
                }
                case DOCX -> {
                    File f = Archivos.destinoLibre(carpeta, base, "docx");
                    pdfADocx(doc, f, op);
                    res.add(f);
                }
                case TXT -> {
                    PDFTextStripper st = new PDFTextStripper();
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i <= n; i++) {
                        st.setStartPage(i);
                        st.setEndPage(i);
                        if (i > 1) sb.append(destino == Formato.TXT ? "\n\n" : String.valueOf(EscritorPdfTexto.SALTO_PAGINA));
                        sb.append(st.getText(doc).stripTrailing());
                    }
                    if (sb.toString().isBlank()) {
                        log.accept("  aviso: el PDF no tiene texto seleccionable (¿es escaneado?)");
                    }
                    File f = Archivos.destinoLibre(carpeta, base, destino.extension);
                    escribirTexto(sb.toString(), destino, f);
                    res.add(f);
                }
                default -> throw new IOException("PDF → " + destino + " no soportado");
            }
        }
        return res;
    }

    /** PDF -> Word: texto de cada página; las páginas sin texto (escaneadas) entran como imagen. */
    private void pdfADocx(PDDocument pdf, File destino, Opciones op) throws IOException {
        int n = pdf.getNumberOfPages();
        PDFTextStripper st = new PDFTextStripper();
        PDFRenderer r = new PDFRenderer(pdf);
        int escaneadas = 0;
        try (XWPFDocument doc = new XWPFDocument(); OutputStream out = Files.newOutputStream(destino.toPath())) {
            for (int i = 1; i <= n; i++) {
                st.setStartPage(i);
                st.setEndPage(i);
                String texto = st.getText(pdf).stripTrailing();
                if (texto.isBlank()) {
                    escaneadas++;
                    insertarImagen(doc, r.renderImageWithDPI(i - 1, Math.min(op.dpi, 200), ImageType.RGB), true);
                } else {
                    for (String linea : texto.split("\\r\\n|\\r|\\n", -1)) {
                        doc.createParagraph().createRun().setText(linea.replaceAll("[\\x00-\\x08\\x0B\\x0E-\\x1F]", ""));
                    }
                }
                if (i < n) doc.createParagraph().createRun().addBreak(BreakType.PAGE);
            }
            doc.write(out);
        }
        if (escaneadas > 0) log.accept("  " + escaneadas + " página(s) sin texto se insertaron como imagen");
    }

    private static void imagenADocx(BufferedImage img, File destino) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); OutputStream out = Files.newOutputStream(destino.toPath())) {
            insertarImagen(doc, img, false);
            doc.write(out);
        }
    }

    /** Inserta una imagen ajustada al área útil de una hoja carta/A4 (6.5 x 9 pulgadas). */
    private static void insertarImagen(XWPFDocument doc, BufferedImage img, boolean jpg) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(jpg ? sinTransparencia(img) : img, jpg ? "jpg" : "png", bytes);
        double w = img.getWidth() * 0.75, h = img.getHeight() * 0.75; // px (96 ppp) -> puntos
        double esc = Math.min(1.0, Math.min(468 / w, 648 / h));
        if (jpg) esc = Math.min(468 / w, 648 / h); // páginas: ocupar el ancho
        XWPFRun run = doc.createParagraph().createRun();
        try {
            run.addPicture(new ByteArrayInputStream(bytes.toByteArray()),
                    jpg ? Document.PICTURE_TYPE_JPEG : Document.PICTURE_TYPE_PNG,
                    jpg ? "pagina.jpg" : "imagen.png", Units.toEMU(w * esc), Units.toEMU(h * esc));
        } catch (org.apache.poi.openxml4j.exceptions.InvalidFormatException e) {
            throw new IOException(e);
        }
    }

    private static void borrarDir(File dir) {
        File[] hijos = dir.listFiles();
        if (hijos != null) for (File h : hijos) h.delete();
        dir.delete();
    }

    // ----------------------------------------------------------------- Word

    private File desdeWord(File entrada, Formato origen, Formato destino, File carpeta, String base, Opciones op)
            throws Exception {
        boolean lo = op.usarLibreOffice && hayLibreOffice();
        if (lo && (destino == Formato.PDF || destino == Formato.DOCX)) {
            log.accept("  usando LibreOffice (conserva el formato)");
            return LibreOffice.convertir(entrada, destino.extension, carpeta, base);
        }
        String texto;
        try (InputStream in = new FileInputStream(entrada)) {
            if (origen == Formato.DOCX) {
                try (XWPFWordExtractor ex = new XWPFWordExtractor(new XWPFDocument(in))) {
                    texto = ex.getText();
                }
            } else {
                try (WordExtractor ex = new WordExtractor(new HWPFDocument(in))) {
                    texto = ex.getText();
                }
            }
        }
        if (destino == Formato.PDF) log.accept("  aviso: sin LibreOffice solo se conserva el texto");
        File f = Archivos.destinoLibre(carpeta, base, destino.extension);
        escribirTexto(texto, destino, f);
        return f;
    }

    // ---------------------------------------------------------------- texto

    static String leerTexto(File f) throws IOException {
        byte[] b = Files.readAllBytes(f.toPath());
        String s;
        try {
            s = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(b)).toString();
        } catch (CharacterCodingException e) {
            s = new String(b, Charset.forName("windows-1252"));
        }
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    private static void escribirTexto(String texto, Formato destino, File f) throws IOException {
        switch (destino) {
            case TXT -> Files.writeString(f.toPath(), texto.replace(EscritorPdfTexto.SALTO_PAGINA, '\n'),
                    StandardCharsets.UTF_8);
            case PDF -> EscritorPdfTexto.escribir(texto, f);
            case DOCX -> escribirDocx(texto, f);
            default -> throw new IOException("Texto → " + destino + " no soportado");
        }
    }

    private static void escribirDocx(String texto, File f) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); OutputStream out = Files.newOutputStream(f.toPath())) {
            String[] paginas = texto.split(String.valueOf(EscritorPdfTexto.SALTO_PAGINA), -1);
            for (int i = 0; i < paginas.length; i++) {
                String[] lineas = paginas[i].split("\r\n|\r|\n", -1);
                for (int j = 0; j < lineas.length; j++) {
                    XWPFRun run = doc.createParagraph().createRun();
                    run.setText(lineas[j].replaceAll("[\\x00-\\x08\\x0B\\x0E-\\x1F]", ""));
                    if (j == lineas.length - 1 && i < paginas.length - 1) run.addBreak(BreakType.PAGE);
                }
            }
            doc.write(out);
        }
    }

    // --------------------------------------------------------------- hojas

    private List<File> desdeHoja(File entrada, Formato origen, Formato destino, File carpeta, String base, Opciones op)
            throws Exception {
        List<File> res = new ArrayList<>();
        if (destino == Formato.PDF && origen != Formato.CSV && op.usarLibreOffice && hayLibreOffice()) {
            log.accept("  usando LibreOffice (conserva el formato)");
            res.add(LibreOffice.convertir(entrada, "pdf", carpeta, base));
            return res;
        }
        // Cargar como lista de hojas -> filas -> celdas
        List<String> nombres = new ArrayList<>();
        List<List<List<String>>> hojas = new ArrayList<>();
        if (origen == Formato.CSV) {
            nombres.add(base);
            hojas.add(Csv.leer(leerTexto(entrada)));
        } else {
            DataFormatter fmt = new DataFormatter();
            try (Workbook wb = WorkbookFactory.create(entrada, null, true)) {
                var evaluador = wb.getCreationHelper().createFormulaEvaluator();
                for (Sheet sh : wb) {
                    List<List<String>> filas = new ArrayList<>();
                    for (Row row : sh) {
                        while (filas.size() < row.getRowNum()) filas.add(new ArrayList<>());
                        List<String> celdas = new ArrayList<>();
                        for (int c = 0; c < Math.max(0, row.getLastCellNum()); c++) {
                            Cell cell = row.getCell(c);
                            celdas.add(cell == null ? "" : fmt.formatCellValue(cell, evaluador));
                        }
                        filas.add(celdas);
                    }
                    nombres.add(sh.getSheetName());
                    hojas.add(filas);
                }
            }
        }
        switch (destino) {
            case CSV -> {
                for (int i = 0; i < hojas.size(); i++) {
                    String nombre = hojas.size() == 1 ? base : base + "_" + nombres.get(i).replaceAll("[\\\\/:*?\"<>|]", "_");
                    File f = Archivos.destinoLibre(carpeta, nombre, "csv");
                    Files.writeString(f.toPath(), "\uFEFF" + Csv.escribir(hojas.get(i)), StandardCharsets.UTF_8);
                    res.add(f);
                }
            }
            case XLSX -> {
                File f = Archivos.destinoLibre(carpeta, base, "xlsx");
                try (XSSFWorkbook wb = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(f.toPath())) {
                    for (int i = 0; i < hojas.size(); i++) {
                        Sheet sh = wb.createSheet(nombres.get(i).replaceAll("[\\\\/:*?\\[\\]]", "_"));
                        List<List<String>> filas = hojas.get(i);
                        for (int r = 0; r < filas.size(); r++) {
                            Row row = sh.createRow(r);
                            for (int c = 0; c < filas.get(r).size(); c++) {
                                String v = filas.get(r).get(c);
                                Cell cell = row.createCell(c);
                                if (v.matches("-?\\d{1,15}(\\.\\d+)?")) cell.setCellValue(Double.parseDouble(v));
                                else cell.setCellValue(v);
                            }
                        }
                    }
                    wb.write(out);
                }
                res.add(f);
            }
            case DOCX -> {
                File f = Archivos.destinoLibre(carpeta, base, "docx");
                try (XWPFDocument doc = new XWPFDocument(); OutputStream out = Files.newOutputStream(f.toPath())) {
                    for (int i = 0; i < hojas.size(); i++) {
                        List<List<String>> filas = hojas.get(i);
                        if (hojas.size() > 1) {
                            XWPFRun t = doc.createParagraph().createRun();
                            t.setBold(true);
                            t.setFontSize(14);
                            t.setText(nombres.get(i));
                        }
                        int cols = filas.stream().mapToInt(List::size).max().orElse(0);
                        if (filas.isEmpty() || cols == 0) continue;
                        XWPFTable tabla = doc.createTable(filas.size(), cols);
                        for (int r = 0; r < filas.size(); r++) {
                            for (int c = 0; c < cols; c++) {
                                String v = c < filas.get(r).size() ? filas.get(r).get(c) : "";
                                XWPFRun run = tabla.getRow(r).getCell(c).getParagraphs().get(0).createRun();
                                run.setText(v);
                                if (r == 0) run.setBold(true);
                            }
                        }
                        doc.createParagraph();
                    }
                    doc.write(out);
                }
                res.add(f);
            }
            case PDF -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < hojas.size(); i++) {
                    if (i > 0) sb.append(EscritorPdfTexto.SALTO_PAGINA);
                    if (hojas.size() > 1) sb.append("== ").append(nombres.get(i)).append(" ==\n\n");
                    for (List<String> fila : hojas.get(i)) sb.append(String.join("  |  ", fila)).append('\n');
                }
                File f = Archivos.destinoLibre(carpeta, base, "pdf");
                EscritorPdfTexto.escribir(sb.toString(), f);
                res.add(f);
            }
            default -> throw new IOException(origen + " → " + destino + " no soportado");
        }
        return res;
    }

    private static Opciones copiar(Opciones o) {
        Opciones c = new Opciones();
        c.carpetaSalida = o.carpetaSalida;
        c.dpi = o.dpi;
        c.calidadJpg = o.calidadJpg;
        c.combinarEnUnPdf = false;
        c.usarLibreOffice = o.usarLibreOffice;
        return c;
    }

    // ----------------------------------------------------------- LibreOffice

    static final class LibreOffice {
        private static String cache;
        private static boolean buscado;

        static synchronized String ruta() {
            if (buscado) return cache;
            buscado = true;
            List<String> c = new ArrayList<>(List.of(
                    "C:\\Program Files\\LibreOffice\\program\\soffice.exe",
                    "C:\\Program Files (x86)\\LibreOffice\\program\\soffice.exe",
                    "/usr/bin/soffice", "/usr/bin/libreoffice",
                    "/Applications/LibreOffice.app/Contents/MacOS/soffice"));
            String path = System.getenv("PATH");
            if (path != null) {
                for (String d : path.split(File.pathSeparator)) {
                    c.add(d + File.separator + "soffice.exe");
                    c.add(d + File.separator + "soffice");
                }
            }
            for (String s : c) {
                if (new File(s).isFile()) return cache = s;
            }
            return null;
        }

        static File convertir(File entrada, String ext, File carpeta, String base) throws Exception {
            String soffice = ruta();
            if (soffice == null) throw new IOException("Se necesita LibreOffice para esta conversión");
            File tmp = Files.createTempDirectory("archivo-lo").toFile();
            try {
                Process p = new ProcessBuilder(soffice, "--headless", "--norestore", "--convert-to", ext,
                        "--outdir", tmp.getAbsolutePath(), entrada.getAbsolutePath())
                        .redirectErrorStream(true).start();
                String salida = new String(p.getInputStream().readAllBytes());
                if (p.waitFor() != 0) throw new IOException("LibreOffice falló: " + salida);
                File[] gen = tmp.listFiles();
                if (gen == null || gen.length == 0) throw new IOException("LibreOffice no generó salida: " + salida);
                File destino = Archivos.destinoLibre(carpeta, base, ext);
                Files.move(gen[0].toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
                return destino;
            } finally {
                File[] r = tmp.listFiles();
                if (r != null) for (File f : r) f.delete();
                tmp.delete();
            }
        }
    }
}
