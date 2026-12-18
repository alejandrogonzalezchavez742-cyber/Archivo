package com.archivo.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

/** Estado vacío: zona punteada con el pingüino invitando a soltar archivos. */
class ZonaVacia extends JComponent {

    private final Image pingui;
    private final int pw, ph;
    boolean resaltada;

    ZonaVacia() {
        BufferedImage img = Tema.imagen("pingui.png");
        ph = 110;
        pw = img == null ? 0 : img.getWidth() * ph / img.getHeight();
        pingui = img == null ? null : img.getScaledInstance(pw, ph, Image.SCALE_REPLICATE);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        int w = getWidth(), h = getHeight();
        g2.setColor(resaltada ? new Color(0xFBE7EA) : new Color(0xFAFAFB));
        g2.fillRoundRect(2, 2, w - 5, h - 5, 16, 16);
        g2.setColor(resaltada ? Tema.CORBATA : new Color(0xC9C9D1));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{7f, 6f}, 0f));
        g2.drawRoundRect(2, 2, w - 5, h - 5, 16, 16);

        // en zonas bajas el pingüino se encoge (o se oculta) para que el texto siempre quepa
        int alto = Math.max(0, Math.min(ph, h - 110));
        int ancho = ph == 0 ? 0 : pw * alto / ph;
        int bloque = alto + 72;
        int y = Math.max(10, (h - bloque) / 2);
        if (pingui != null && alto >= 30) g2.drawImage(pingui, (w - ancho) / 2, y, ancho, alto, null);
        y += (alto >= 30 ? alto : 0) + 26;
        centrar(g2, resaltada ? "¡Suéltalos!" : "Suelta tus archivos aquí", new Font("Segoe UI", Font.BOLD, 16), Tema.TEXTO, w, y);
        centrar(g2, "o haz clic para elegirlos  ·  también carpetas completas",
                new Font("Segoe UI", Font.PLAIN, 13), Tema.TEXTO_SUAVE, w, y + 22);
        centrar(g2, "PNG · JPG · BMP · GIF · TIFF · WEBP · PDF · DOCX · DOC · TXT · MD · XLSX · XLS · CSV",
                new Font("Segoe UI", Font.PLAIN, 11), new Color(0xA0A0A8), w, y + 44);
        g2.dispose();
    }

    private static void centrar(Graphics2D g2, String s, Font f, Color c, int w, int y) {
        g2.setFont(f);
        g2.setColor(c);
        g2.drawString(s, (w - g2.getFontMetrics().stringWidth(s)) / 2, y);
    }
}
