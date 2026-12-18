package com.archivo;

import com.archivo.ui.Tema;
import com.archivo.ui.VentanaPrincipal;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Punto de entrada de "archivo": conversor de imágenes, documentos y formatos derivados.
 */
public class Archivo {

    public static void main(String[] args) {
        // logger simple de log4j (usado por PDFBox/POI) sin avisos en consola
        System.setProperty("log4j2.loggerContextFactory", "org.apache.logging.log4j.simple.SimpleLoggerContextFactory");
        System.setProperty("org.apache.logging.log4j.simplelog.StatusLogger.level", "OFF");
        ImageIO.scanForPlugins(); // registra lectores extra (WebP)
        Tema.aplicar();
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}
