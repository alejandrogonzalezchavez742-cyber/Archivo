package com.archivo.ui;

import com.archivo.conversion.Formato;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import java.awt.Image;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.UIManager;

/** Paleta "pingüino de traje": carbón, blanco y rojo corbata. */
public final class Tema {
    private Tema() {}

    public static final Color CARBON = new Color(0x1E1E20);
    public static final Color CARBON_2 = new Color(0x2C2C31);
    public static final Color FONDO = new Color(0xF3F3F5);
    public static final Color TARJETA = Color.WHITE;
    public static final Color BORDE = new Color(0xE3E3E8);
    public static final Color TEXTO = new Color(0x1E1E20);
    public static final Color TEXTO_SUAVE = new Color(0x75757D);
    public static final Color CORBATA = new Color(0xB5112A);
    public static final Color VERDE = new Color(0x22A05A);
    public static final Color PICO = new Color(0xF2A23A);

    public static void aplicar() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#B5112A"));
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("ProgressBar.arc", 999);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Panel.background", FONDO);
        UIManager.put("ToggleButton.selectedBackground", CORBATA);
        UIManager.put("ToggleButton.selectedForeground", Color.WHITE);
        UIManager.put("List.selectionBackground", new Color(0xFBE7EA));
        UIManager.put("List.selectionForeground", TEXTO);
        UIManager.put("List.selectionInactiveBackground", new Color(0xF4ECED));
        UIManager.put("List.selectionInactiveForeground", TEXTO);
        UIManager.put("TitlePane.background", CARBON);
        UIManager.put("TitlePane.inactiveBackground", CARBON);
        UIManager.put("TitlePane.foreground", Color.WHITE);
        UIManager.put("TitlePane.inactiveForeground", new Color(0xB0B0B8));
    }

    /** Color de la etiqueta según el tipo de archivo. */
    public static Color colorDe(Formato f) {
        if (f == null) return TEXTO_SUAVE;
        return switch (f.tipo) {
            case IMAGEN -> new Color(0x2E8B57);
            case DOCUMENTO -> f == Formato.PDF ? CORBATA : new Color(0x2F5FD0);
            case TEXTO -> new Color(0x5B5B66);
            case HOJA -> new Color(0x1E7A45);
            case OFFICE -> new Color(0xD0641E);
        };
    }

    public static BufferedImage imagen(String nombre) {
        try (InputStream in = Tema.class.getResourceAsStream("/com/archivo/img/" + nombre)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    public static List<Image> iconosVentana() {
        List<Image> l = new ArrayList<>();
        for (int n : new int[]{16, 24, 32, 48, 64, 128, 256}) {
            Image i = imagen("icono_" + n + ".png");
            if (i != null) l.add(i);
        }
        return l;
    }
}
