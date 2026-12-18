package com.archivo.ui;

import com.archivo.conversion.Conversor;
import com.archivo.conversion.Formato;
import com.archivo.conversion.Opciones;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.DefaultListModel;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Ventana principal de "archivo". */
public class VentanaPrincipal extends JFrame {

    private final DefaultListModel<File> modelo = new DefaultListModel<>();
    private final JList<File> lista = new JList<>(modelo);
    private final CardLayout tarjetasLista = new CardLayout();
    private final JPanel contenedorLista = new JPanel(tarjetasLista);
    private final ZonaVacia zonaVacia = new ZonaVacia();
    private final JLabel lblCuenta = new JLabel();

    private final JPanel chips = new JPanel(new GridLayout(0, 4, 8, 8));
    private final JLabel lblAplica = new JLabel();
    private final java.util.Map<Formato, Integer> cuentaDestinos = new java.util.EnumMap<>(Formato.class);
    private ButtonGroup grupoChips = new ButtonGroup();
    private Formato destino;

    private final JRadioButton rbMisma = new JRadioButton("Junto al archivo original", true);
    private final JRadioButton rbOtra = new JRadioButton("En otra carpeta:");
    private final JTextField txtCarpeta = new JTextField();
    private final JButton btnCarpeta = new JButton("Elegir…");
    private final JSpinner spDpi = new JSpinner(new SpinnerNumberModel(150, 36, 600, 12));
    private final JSlider slCalidad = new JSlider(10, 100, 90);
    private final JLabel lblCalidad = new JLabel("90 %");
    private final JCheckBox chkCombinar = new JCheckBox("Unir todo en un solo PDF");
    private final JCheckBox chkLibreOffice = new JCheckBox("Usar LibreOffice para Office → PDF");
    private final JPanel filaDpi = new JPanel(new BorderLayout(10, 0));
    private final JPanel filaCalidad = new JPanel(new BorderLayout(10, 0));

    private final JButton btnConvertir = new JButton("Convertir");
    private final JButton btnAbrir = new JButton("Abrir carpeta");
    private final JProgressBar progreso = new JProgressBar();
    private final JTextArea txtLog = new JTextArea();
    private final boolean hayLibreOffice = Conversor.hayLibreOffice();
    private boolean compacto;
    private File ultimaSalida;

    public VentanaPrincipal() {
        super("archivo");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(Tema.iconosVentana());
        getRootPane().putClientProperty("JRootPane.titleBarBackground", Tema.CARBON);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", Color.WHITE);
        java.awt.Rectangle pantalla = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        compacto = pantalla.height < 800 || pantalla.width < 1100;
        construir();
        actualizarDestinos();
        setMinimumSize(new Dimension(Math.min(760, pantalla.width), Math.min(520, pantalla.height)));
        setSize(Math.min(1080, pantalla.width - 40), Math.min(740, pantalla.height - 40));
        setLocationRelativeTo(null);
        if (compacto) setExtendedState(MAXIMIZED_BOTH); // laptops / pantallas pequeñas
        log("¡Hola! Arrastra archivos o haz clic en la zona punteada para empezar.");
        if (!hayLibreOffice) {
            log("LibreOffice no está instalado: Word/Excel → PDF conservarán solo el texto.");
        }
    }

    // ================================================================= UI

    private void construir() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Tema.FONDO);
        raiz.add(cabecera(), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new GridBagLayout());
        cuerpo.setBackground(Tema.FONDO);
        cuerpo.setBorder(compacto ? BorderFactory.createEmptyBorder(10, 12, 12, 12) : BorderFactory.createEmptyBorder(16, 18, 18, 18));
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        int sep = compacto ? 10 : 14;
        // la lista se queda con el espacio sobrante; el panel de opciones tiene ancho fijo
        JComponent archivos = tarjetaArchivos();
        archivos.setPreferredSize(new Dimension(300, 300));
        archivos.setMinimumSize(new Dimension(300, 200));
        JComponent opciones = tarjetaOpciones();
        Dimension dOp = new Dimension(compacto ? 330 : 380, 300);
        opciones.setPreferredSize(dOp);
        opciones.setMinimumSize(new Dimension(dOp.width, 200));
        g.gridx = 0; g.gridy = 0; g.weightx = 1; g.weighty = 1;
        g.insets = new Insets(0, 0, sep, sep);
        cuerpo.add(archivos, g);
        g.gridx = 1; g.weightx = 0; g.insets = new Insets(0, 0, sep, 0);
        cuerpo.add(opciones, g);
        g.gridx = 0; g.gridy = 1; g.gridwidth = 2; g.weighty = 0; g.insets = new Insets(0, 0, 0, 0);
        cuerpo.add(barraInferior(), g);
        raiz.add(cuerpo, BorderLayout.CENTER);
        setContentPane(raiz);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.CTRL_DOWN_MASK), "abrir");
        getRootPane().getActionMap().put("abrir", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { elegirArchivos(); }
        });
    }

    /** Cabecera pintada a mano: el título nunca se corta y el subtítulo se recorta con "…" si no cabe. */
    private JComponent cabecera() {
        BufferedImage img = Tema.imagen("pingui.png");
        int ph = compacto ? 44 : 62, pw = img == null ? 0 : img.getWidth() * ph / img.getHeight();
        Image pingui = img == null ? null : img.getScaledInstance(pw, ph, Image.SCALE_REPLICATE);
        Font fTitulo = new Font("Segoe UI", Font.BOLD, compacto ? 22 : 28);
        Font fSub = new Font("Segoe UI", Font.PLAIN, compacto ? 12 : 13);
        String subtitulo = "Convierte imágenes, documentos y hojas de cálculo en segundos";
        int alto = ph + (compacto ? 18 : 30);

        JComponent pill = pastilla(hayLibreOffice ? "LibreOffice activo" : "Modo básico (sin LibreOffice)",
                hayLibreOffice ? new Color(0x3DBE6E) : Tema.PICO);
        JPanel cab = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                g2.setPaint(new GradientPaint(0, 0, Tema.CARBON, getWidth(), 0, Tema.CARBON_2));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Tema.CORBATA); // línea "corbata"
                g2.fillRect(0, getHeight() - 3, getWidth(), 3);
                int x = 22, yTop = (getHeight() - 3 - ph) / 2;
                if (pingui != null) g2.drawImage(pingui, x, yTop, null);
                x += pw + 14;
                int limite = (pill.getParent().isVisible() ? pill.getParent().getX() : getWidth()) - 16;
                g2.setFont(fTitulo);
                g2.setColor(Color.WHITE);
                var fmT = g2.getFontMetrics();
                int yT = yTop + fmT.getAscent() - (compacto ? 2 : 4);
                g2.drawString("archivo", x, yT);
                g2.setFont(fSub);
                g2.setColor(new Color(0xB4B4BC));
                var fmS = g2.getFontMetrics();
                String sub = subtitulo;
                while (sub.length() > 4 && x + fmS.stringWidth(sub) > limite) sub = sub.substring(0, sub.length() - 2).stripTrailing() + "…";
                if (x + fmS.stringWidth(sub) <= limite) g2.drawString(sub, x, yT + fmS.getHeight() + 2);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(super.getPreferredSize().width, alto);
            }
        };
        cab.setBorder(BorderFactory.createEmptyBorder(0, 22, 3, 22));
        JPanel der = new JPanel(new GridBagLayout());
        der.setOpaque(false);
        der.add(pill);
        cab.add(der, BorderLayout.EAST);
        // en ventanas angostas se oculta la pastilla para dar espacio al título
        cab.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                boolean v = cab.getWidth() > 760;
                if (der.isVisible() != v) { der.setVisible(v); cab.revalidate(); }
                cab.repaint();
            }
        });
        return cab;
    }

    private static JComponent pastilla(String texto, Color punto) {
        String hex = String.format("#%06x", punto.getRGB() & 0xFFFFFF);
        JLabel l = new JLabel("<html><font color='" + hex + "'>●</font>&nbsp;&nbsp;" + texto + "</html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setForeground(new Color(0xDADAE0));
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        l.setToolTipText(punto.equals(Tema.PICO)
                ? "Instala LibreOffice para conservar el formato al pasar Word/Excel/PowerPoint a PDF"
                : "Las conversiones de Office conservan el formato completo");
        return l;
    }

    private JComponent tarjetaArchivos() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel tit = new JPanel();
        tit.setLayout(new BoxLayout(tit, BoxLayout.X_AXIS));
        tit.setOpaque(false);
        tit.add(titulo("Tus archivos"));
        lblCuenta.setForeground(Tema.TEXTO_SUAVE);
        tit.add(Box.createHorizontalStrut(8));
        tit.add(lblCuenta);
        lblCuenta.setMinimumSize(new Dimension(0, 0));
        top.add(tit, BorderLayout.CENTER); // CENTER: se recorta en vez de encimarse

        JButton btnAgregar = new JButton("+  Agregar");
        btnAgregar.setToolTipText("Agregar archivos (Ctrl+O)");
        btnAgregar.setBackground(Tema.VERDE);
        btnAgregar.setForeground(Color.WHITE);
        btnAgregar.setFont(btnAgregar.getFont().deriveFont(Font.BOLD));
        btnAgregar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnAgregar.setFocusable(false);
        JButton btnQuitar = botonPlano("Quitar");
        JButton btnLimpiar = botonPlano("Limpiar");
        btnAgregar.addActionListener(e -> elegirArchivos());
        btnQuitar.addActionListener(e -> quitarSeleccion());
        btnLimpiar.addActionListener(e -> { modelo.clear(); actualizarDestinos(); });
        JPanel bts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        bts.setOpaque(false);
        bts.add(btnQuitar);
        bts.add(btnLimpiar);
        bts.add(btnAgregar);
        top.add(bts, BorderLayout.EAST);
        t.add(top, BorderLayout.NORTH);

        lista.setCellRenderer(new FilaArchivo());
        lista.setFixedCellHeight(52);
        lista.setFixedCellWidth(50); // ancho real = el del panel; las rutas largas se recortan con "…"
        lista.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "quitar");
        lista.getActionMap().put("quitar", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { quitarSeleccion(); }
        });
        JScrollPane sp = new JScrollPane(lista);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createLineBorder(Tema.BORDE));

        zonaVacia.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { elegirArchivos(); }
        });
        contenedorLista.setOpaque(false);
        contenedorLista.add(zonaVacia, "vacio");
        contenedorLista.add(sp, "lista");
        t.add(contenedorLista, BorderLayout.CENTER);

        TransferHandler th = new SoltarArchivos();
        for (JComponent c : new JComponent[]{t, lista, zonaVacia, sp}) c.setTransferHandler(th);
        return t;
    }

    private JComponent tarjetaOpciones() {
        Tarjeta tarjeta = new Tarjeta(new BorderLayout());
        JPanel t = new PanelScroll(new GridBagLayout());
        t.setOpaque(false);
        JScrollPane scroll = new JScrollPane(t);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        tarjeta.add(scroll);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        t.add(titulo("Convertir a"), g);
        g.gridy++; g.insets = new Insets(10, 0, 0, 0);
        chips.setOpaque(false);
        t.add(chips, g);
        g.gridy++; g.insets = new Insets(8, 0, 0, 0);
        lblAplica.setForeground(Tema.PICO.darker());
        lblAplica.setFont(lblAplica.getFont().deriveFont(12f));
        t.add(lblAplica, g);

        g.gridy++; g.insets = new Insets(16, 0, 12, 0);
        t.add(new JSeparator(), g);

        g.gridy++; g.insets = new Insets(0, 0, 6, 0);
        t.add(subtitulo("Guardar"), g);
        ButtonGroup bg = new ButtonGroup();
        bg.add(rbMisma);
        bg.add(rbOtra);
        rbMisma.setOpaque(false);
        rbOtra.setOpaque(false);
        g.gridy++; g.insets = new Insets(0, 0, 2, 0);
        t.add(rbMisma, g);
        JPanel filaOtra = new JPanel(new BorderLayout(8, 0));
        filaOtra.setOpaque(false);
        filaOtra.add(rbOtra, BorderLayout.WEST);
        filaOtra.add(txtCarpeta, BorderLayout.CENTER);
        filaOtra.add(btnCarpeta, BorderLayout.EAST);
        txtCarpeta.putClientProperty("JTextField.placeholderText", "Selecciona una carpeta");
        g.gridy++;
        t.add(filaOtra, g);
        rbMisma.addActionListener(e -> actualizarOpciones());
        rbOtra.addActionListener(e -> actualizarOpciones());
        btnCarpeta.addActionListener(e -> elegirCarpeta());

        g.gridy++; g.insets = new Insets(16, 0, 6, 0);
        t.add(subtitulo("Ajustes"), g);

        filaDpi.setOpaque(false);
        filaDpi.add(new JLabel("Resolución de páginas PDF (ppp)"), BorderLayout.CENTER);
        spDpi.setPreferredSize(new Dimension(80, spDpi.getPreferredSize().height));
        filaDpi.add(spDpi, BorderLayout.EAST);
        g.gridy++; g.insets = new Insets(2, 0, 4, 0);
        t.add(filaDpi, g);

        filaCalidad.setOpaque(false);
        filaCalidad.add(new JLabel("Calidad JPG"), BorderLayout.WEST);
        slCalidad.setOpaque(false);
        slCalidad.addChangeListener(e -> lblCalidad.setText(slCalidad.getValue() + " %"));
        filaCalidad.add(slCalidad, BorderLayout.CENTER);
        lblCalidad.setPreferredSize(new Dimension(42, 20));
        filaCalidad.add(lblCalidad, BorderLayout.EAST);
        g.gridy++;
        t.add(filaCalidad, g);

        chkCombinar.setOpaque(false);
        g.gridy++;
        t.add(chkCombinar, g);

        chkLibreOffice.setOpaque(false);
        chkLibreOffice.setSelected(hayLibreOffice);
        chkLibreOffice.setEnabled(hayLibreOffice);
        chkLibreOffice.setToolTipText(hayLibreOffice ? "Conserva el formato original"
                : "Instala LibreOffice (gratis) para activar esta opción");
        chkLibreOffice.addActionListener(e -> actualizarDestinos());
        g.gridy++;
        t.add(chkLibreOffice, g);

        g.gridy++; g.weighty = 1; g.fill = GridBagConstraints.BOTH;
        JPanel relleno = new JPanel();
        relleno.setOpaque(false);
        t.add(relleno, g);
        return tarjeta;
    }

    private JComponent barraInferior() {
        Tarjeta t = new Tarjeta(new BorderLayout(14, 10));
        txtLog.setEditable(false);
        txtLog.setLineWrap(true);
        txtLog.setWrapStyleWord(true);
        txtLog.setRows(compacto ? 3 : 4);
        txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txtLog.setForeground(new Color(0x4A4A52));
        txtLog.setBackground(new Color(0xFAFAFB));
        txtLog.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane sp = new JScrollPane(txtLog);
        sp.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        t.add(sp, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new GridBagLayout());
        acciones.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 10, 0);
        progreso.setStringPainted(true);
        progreso.setString("Esperando archivos");
        progreso.setPreferredSize(new Dimension(300, 22));
        acciones.add(progreso, g);

        btnConvertir.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnConvertir.setBackground(Tema.CORBATA);
        btnConvertir.setForeground(Color.WHITE);
        btnConvertir.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnConvertir.setPreferredSize(new Dimension(170, 44));
        btnConvertir.putClientProperty("JButton.buttonType", "roundRect");
        btnConvertir.addActionListener(e -> convertir());
        btnAbrir.setPreferredSize(new Dimension(120, 44));
        btnAbrir.setEnabled(false);
        btnAbrir.addActionListener(e -> abrirCarpeta());
        g.gridy = 1; g.gridwidth = 1; g.insets = new Insets(0, 0, 0, 8);
        acciones.add(btnAbrir, g);
        g.gridx = 1; g.insets = new Insets(0, 0, 0, 0);
        acciones.add(btnConvertir, g);
        t.add(acciones, BorderLayout.EAST);
        return t;
    }

    private static JLabel titulo(String s) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("Segoe UI", Font.BOLD, 16));
        l.setForeground(Tema.TEXTO);
        return l;
    }

    private static JLabel subtitulo(String s) {
        JLabel l = new JLabel(s.toUpperCase());
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(Tema.TEXTO_SUAVE);
        return l;
    }

    private static JButton botonPlano(String s) {
        JButton b = new JButton(s);
        b.putClientProperty("JButton.buttonType", "borderless");
        b.setForeground(Tema.TEXTO_SUAVE);
        b.setFocusable(false);
        b.setMargin(new Insets(2, 6, 2, 6));
        return b;
    }

    private class SoltarArchivos extends TransferHandler {
        @Override
        public boolean canImport(TransferSupport s) {
            boolean ok = s.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            if (ok && !zonaVacia.resaltada) { zonaVacia.resaltada = true; zonaVacia.repaint(); }
            return ok;
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean importData(TransferSupport s) {
            zonaVacia.resaltada = false;
            try {
                agregar((List<File>) s.getTransferable().getTransferData(DataFlavor.javaFileListFlavor));
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    // ============================================================= lógica

    private void agregar(List<File> archivos) {
        int ignorados = agregarRec(archivos);
        if (ignorados > 0) log(ignorados + " archivo(s) ignorado(s): formato no soportado.");
        actualizarDestinos();
    }

    private int agregarRec(List<File> archivos) {
        int ignorados = 0;
        for (File f : archivos) {
            if (f.isDirectory()) {
                File[] hijos = f.listFiles();
                if (hijos != null) ignorados += agregarRec(List.of(hijos));
            } else if (Formato.de(f) != null) {
                if (!modelo.contains(f)) modelo.addElement(f);
            } else {
                ignorados++;
            }
        }
        return ignorados;
    }

    private void quitarSeleccion() {
        for (File f : lista.getSelectedValuesList()) modelo.removeElement(f);
        actualizarDestinos();
    }

    private void elegirArchivos() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Elegir archivos para convertir");
        fc.setMultiSelectionEnabled(true);
        List<String> exts = new ArrayList<>();
        for (Formato f : Formato.values()) exts.add(f.extension);
        exts.add("jpeg");
        exts.add("tif");
        fc.setFileFilter(new FileNameExtensionFilter("Archivos soportados", exts.toArray(String[]::new)));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) agregar(List.of(fc.getSelectedFiles()));
    }

    private void elegirCarpeta() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Carpeta de salida");
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            txtCarpeta.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    /** Los "chips" muestran todos los formatos posibles; los archivos que no lo admiten se omiten. */
    private void actualizarDestinos() {
        boolean lo = hayLibreOffice && chkLibreOffice.isSelected();
        cuentaDestinos.clear();
        for (int i = 0; i < modelo.size(); i++) {
            for (Formato d : Formato.de(modelo.get(i)).destinos(lo)) cuentaDestinos.merge(d, 1, Integer::sum);
        }
        chips.removeAll();
        grupoChips = new ButtonGroup();
        if (cuentaDestinos.isEmpty()) {
            destino = null;
            chips.setLayout(new BorderLayout());
            JLabel vacio = new JLabel(modelo.isEmpty()
                    ? "<html>Agrega archivos y aquí aparecerán<br>los formatos disponibles.</html>"
                    : "<html>Estos archivos necesitan LibreOffice<br>para poder convertirse.</html>");
            vacio.setForeground(Tema.TEXTO_SUAVE);
            vacio.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
            chips.add(vacio);
        } else {
            chips.setLayout(new GridLayout(0, 4, 8, 8));
            if (destino == null || !cuentaDestinos.containsKey(destino)) {
                // por defecto, el formato que admiten más archivos
                destino = cuentaDestinos.entrySet().stream()
                        .max(java.util.Map.Entry.comparingByValue()).get().getKey();
            }
            for (Formato f : cuentaDestinos.keySet()) {
                JToggleButton b = new JToggleButton(f.etiqueta(), f == destino);
                b.setFont(new Font("Segoe UI", Font.BOLD, 13));
                b.setPreferredSize(new Dimension(60, compacto ? 32 : 38));
                b.setMargin(new Insets(2, 4, 2, 4));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.setToolTipText(f.etiqueta() + " (." + f.extension + ") · aplica a "
                        + cuentaDestinos.get(f) + " de " + modelo.size() + " archivo(s)");
                b.addActionListener(e -> { destino = f; actualizarOpciones(); });
                grupoChips.add(b);
                chips.add(b);
            }
        }
        chips.revalidate();
        chips.repaint();

        int n = modelo.size();
        lblCuenta.setText(n == 0 ? "" : n + (n == 1 ? " archivo" : " archivos"));
        tarjetasLista.show(contenedorLista, n == 0 ? "vacio" : "lista");
        zonaVacia.resaltada = false;
        if (progreso.getValue() == 0) progreso.setString(n == 0 ? "Esperando archivos" : "Listo para convertir");
        actualizarOpciones();
    }

    private void actualizarOpciones() {
        boolean otra = rbOtra.isSelected();
        txtCarpeta.setEnabled(otra);
        btnCarpeta.setEnabled(otra);
        boolean hayPdf = false;
        for (int i = 0; i < modelo.size(); i++) hayPdf |= Formato.de(modelo.get(i)) == Formato.PDF;
        boolean aImagen = destino != null && destino.tipo == Formato.Tipo.IMAGEN;
        filaDpi.setVisible(hayPdf && aImagen);
        filaCalidad.setVisible(destino == Formato.JPG);
        chkCombinar.setVisible(destino == Formato.PDF && modelo.size() > 1);
        btnConvertir.setEnabled(destino != null);
        btnConvertir.setText(destino == null ? "Convertir" : "Convertir a " + destino.etiqueta());
        int aplica = destino == null ? 0 : cuentaDestinos.getOrDefault(destino, 0);
        lblAplica.setText(destino != null && aplica < modelo.size()
                ? "Se convertirán " + aplica + " de " + modelo.size() + " archivos (los demás no admiten "
                  + destino.etiqueta() + ")" : " ");
    }

    private void convertir() {
        Formato dest = destino;
        if (dest == null || modelo.isEmpty()) return;
        Opciones op = new Opciones();
        if (rbOtra.isSelected()) {
            File c = new File(txtCarpeta.getText().trim());
            if (txtCarpeta.getText().isBlank() || !(c.isDirectory() || c.mkdirs())) {
                JOptionPane.showMessageDialog(this, "Elige una carpeta de salida válida.", "archivo",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            op.carpetaSalida = c;
        }
        op.dpi = (Integer) spDpi.getValue();
        op.calidadJpg = slCalidad.getValue() / 100f;
        op.combinarEnUnPdf = chkCombinar.isVisible() && chkCombinar.isSelected();
        op.usarLibreOffice = chkLibreOffice.isSelected();

        List<File> archivos = new ArrayList<>();
        boolean lo = hayLibreOffice && op.usarLibreOffice;
        for (int i = 0; i < modelo.size(); i++) {
            File f = modelo.get(i);
            if (Formato.de(f).destinos(lo).contains(dest)) archivos.add(f);
            else log("Omitido " + f.getName() + ": no se puede convertir a " + dest.etiqueta());
        }
        if (archivos.isEmpty()) return;

        btnConvertir.setEnabled(false);
        progreso.setMaximum(op.combinarEnUnPdf ? 1 : archivos.size());
        progreso.setValue(0);
        progreso.setString("Convirtiendo…");

        new SwingWorker<int[], String>() {
            @Override
            protected int[] doInBackground() {
                Conversor conv = new Conversor(this::publish);
                int ok = 0, err = 0;
                if (op.combinarEnUnPdf) {
                    File carpeta = op.carpetaSalida != null ? op.carpetaSalida
                            : archivos.get(0).getAbsoluteFile().getParentFile();
                    File d = siguienteLibre(carpeta, "combinado", "pdf");
                    publish("Uniendo " + archivos.size() + " archivos en " + d.getName());
                    try {
                        conv.combinarEnPdf(archivos, d, op);
                        publish("  ✔ " + d.getAbsolutePath());
                        ultimaSalida = carpeta;
                        ok++;
                    } catch (Throwable ex) {
                        publish("  ✘ " + mensaje(ex));
                        err++;
                    }
                    return new int[]{ok, err};
                }
                for (int i = 0; i < archivos.size(); i++) {
                    File f = archivos.get(i);
                    publish(f.getName() + " → " + dest.etiqueta());
                    try {
                        for (File r : conv.convertir(f, dest, op)) {
                            publish("  ✔ " + r.getAbsolutePath());
                            ultimaSalida = r.getParentFile();
                        }
                        ok++;
                    } catch (Throwable ex) {
                        publish("  ✘ " + mensaje(ex));
                        err++;
                    }
                    final int n = i + 1;
                    SwingUtilities.invokeLater(() -> {
                        progreso.setValue(n);
                        progreso.setString("Convirtiendo… " + n + " de " + archivos.size());
                    });
                }
                return new int[]{ok, err};
            }

            @Override
            protected void process(List<String> lineas) {
                lineas.forEach(VentanaPrincipal.this::log);
            }

            @Override
            protected void done() {
                try {
                    int[] r = get();
                    progreso.setValue(progreso.getMaximum());
                    progreso.setString(r[1] == 0 ? "¡Listo! " + r[0] + " convertido(s)"
                            : r[0] + " correcto(s), " + r[1] + " con error");
                    log("Terminado: " + r[0] + " correcto(s), " + r[1] + " con error.");
                } catch (Exception ex) {
                    log("Error: " + mensaje(ex));
                }
                btnAbrir.setEnabled(ultimaSalida != null);
                actualizarOpciones();
            }
        }.execute();
    }

    private static File siguienteLibre(File carpeta, String base, String ext) {
        File f = new File(carpeta, base + "." + ext);
        int i = 1;
        while (f.exists()) f = new File(carpeta, base + " (" + i++ + ")." + ext);
        return f;
    }

    private static String mensaje(Throwable ex) {
        String m = ex.getMessage();
        return ex.getClass().getSimpleName() + (m != null ? ": " + m : "");
    }

    private void abrirCarpeta() {
        try {
            Desktop.getDesktop().open(ultimaSalida);
        } catch (Exception ex) {
            log("No se pudo abrir la carpeta: " + mensaje(ex));
        }
    }

    private void log(String s) {
        txtLog.append("[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "]  " + s + "\n");
        txtLog.setCaretPosition(txtLog.getDocument().getLength());
    }

    /** Solo para pruebas/capturas: agrega archivos desde código. */
    public void agregarArchivos(List<File> archivos) {
        agregar(archivos);
    }

    /** Panel que se ajusta al ancho del scroll y solo desplaza en vertical. */
    private static class PanelScroll extends JPanel implements javax.swing.Scrollable {
        PanelScroll(java.awt.LayoutManager lm) { super(lm); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
