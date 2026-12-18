package com.archivo.ui;

import com.archivo.conversion.Formato;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

/** Renderiza cada archivo de la lista: etiqueta de color + nombre + tamaño y carpeta. */
class FilaArchivo extends JPanel implements ListCellRenderer<File> {

    private final Etiqueta etiqueta = new Etiqueta();
    private final JLabel nombre = new JLabel();
    private final JLabel detalle = new JLabel();

    FilaArchivo() {
        super(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 13f));
        detalle.setFont(detalle.getFont().deriveFont(11.5f));
        detalle.setForeground(Tema.TEXTO_SUAVE);
        JPanel textos = new JPanel(new GridLayout(2, 1));
        textos.setOpaque(false);
        textos.add(nombre);
        textos.add(detalle);
        add(etiqueta, BorderLayout.WEST);
        add(textos, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends File> l, File f, int i, boolean sel, boolean foco) {
        Formato fo = Formato.de(f);
        etiqueta.texto = fo == null ? "?" : fo.toString();
        etiqueta.color = Tema.colorDe(fo);
        nombre.setText(f.getName());
        nombre.setForeground(Tema.TEXTO);
        detalle.setText(tamano(f.length()) + "   ·   " + f.getAbsoluteFile().getParent());
        setBackground(sel ? l.getSelectionBackground() : (i % 2 == 0 ? Color.WHITE : new Color(0xFAFAFB)));
        setToolTipText(f.getAbsolutePath());
        return this;
    }

    static String tamano(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format("%.1f KB", b / 1024.0);
        return String.format("%.1f MB", b / (1024.0 * 1024));
    }

    /** Pastilla redondeada con la extensión. */
    static class Etiqueta extends JComponent {
        String texto = "";
        Color color = Color.GRAY;

        Etiqueta() {
            setPreferredSize(new Dimension(50, 34));
            setFont(new Font("Segoe UI", Font.BOLD, 11));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setColor(color);
            g2.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(getFont());
            var fm = g2.getFontMetrics();
            g2.drawString(texto, (getWidth() - fm.stringWidth(texto)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
