package my_project.view;

import my_project.model.Figur;
import com.intellij.uiDesigner.core.GridConstraints;
import com.intellij.uiDesigner.core.GridLayoutManager;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

public class FarbAuswahl {
    // Diese Attribute sind mit deiner FarbAuswahl.form verbunden.
    private JPanel hauptPanel;
    private JPanel platz;
    private JLabel wähleDeineFarbe;
    private JTextField rotFeld;
    private JTextField hexFeld;
    private JTextField blauFeld;
    private JTextField gruenFeld;
    private JButton bestaetigenButton;
    private JPanel farbVorschauPanel;
    private JPanel figurVorschauPanel;
    private JPanel farbSpektrumPanel;
    private JPanel farbTonPanel;
    private JPanel platzRGB;
    private JLabel statusLabel;

    // HSB: Farbton, Sättigung und Helligkeit zwischen 0 und 1.
    private float farbton, saettigung, helligkeit;
    private Color farbe = new Color(24, 52, 84);
    private final Figur figur = new Figur();
    private BufferedImage figurBild;
    private JPanel spektrum;
    private JPanel tonLeiste;
    private JPanel figurAnzeige;
    private boolean aktualisiertEingaben;
    private boolean gueltigeEingabe = true;
    private Consumer<Color> bestaetigungsAktion;

    public FarbAuswahl() {
        // Wie beim VerbindungsFenster: Fallback, falls die .form nicht kompiliert wurde.
        if (hauptPanel == null) formOhneCompiler();
        if (wähleDeineFarbe.getText().trim().isEmpty()) {
            wähleDeineFarbe.setText("Wähle deine Farbe");
        }
        if (bestaetigenButton.getText().equals("Button")) {
            bestaetigenButton.setText("Farbe bestätigen");
        }
        rotFeld.setToolTipText("Rot: 0 bis 255");
        gruenFeld.setToolTipText("Grün: 0 bis 255");
        blauFeld.setToolTipText("Blau: 0 bis 255");
        hexFeld.setToolTipText("HEX: #RRGGBB");

        grafikenEinrichten();
        eingabenBeobachten(hexFeld, true);
        eingabenBeobachten(rotFeld, false);
        eingabenBeobachten(gruenFeld, false);
        eingabenBeobachten(blauFeld, false);
        bestaetigenButton.addActionListener(e -> bestaetigen());
        farbeSetzen(farbe, true, true);
    }

    private void grafikenEinrichten() {
        spektrum = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                zeichneSpektrum((Graphics2D) g, getWidth(), getHeight());
            }
        };
        spektrum.setPreferredSize(new Dimension(275, 235));
        farbSpektrumPanel.setLayout(new BorderLayout());
        farbSpektrumPanel.add(spektrum, BorderLayout.CENTER);

        tonLeiste = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                zeichneFarbton((Graphics2D) g, getWidth(), getHeight());
            }
        };
        tonLeiste.setPreferredSize(new Dimension(275, 24));
        farbTonPanel.setLayout(new BorderLayout());
        farbTonPanel.add(tonLeiste, BorderLayout.CENTER);
        mausEinrichten(spektrum, true);
        mausEinrichten(tonLeiste, false);

        figurAnzeige = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (figurBild == null) return;
                Graphics2D grafik = (Graphics2D) g.create();
                grafik.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double faktor = Math.min((getWidth() - 8.0) / figurBild.getWidth(),
                        (getHeight() - 8.0) / figurBild.getHeight());
                if (faktor > 0) {
                    int b = (int) (figurBild.getWidth() * faktor);
                    int h = (int) (figurBild.getHeight() * faktor);
                    grafik.drawImage(figurBild, (getWidth()-b)/2, (getHeight()-h)/2, b, h, null);
                }
                grafik.dispose();
            }
        };
        figurAnzeige.setPreferredSize(new Dimension(100, 105));
        figurVorschauPanel.setLayout(new BorderLayout());
        figurVorschauPanel.add(figurAnzeige, BorderLayout.CENTER);
        farbVorschauPanel.setOpaque(true);
        farbVorschauPanel.setPreferredSize(new Dimension(100, 50));
    }

    private void zeichneSpektrum(Graphics2D g, int b, int h) {
        if (b < 2 || h < 2) return;
        Graphics2D grafik = (Graphics2D) g.create();
        Color rein = Color.getHSBColor(farbton, 1, 1);
        grafik.setPaint(new GradientPaint(0, 0, Color.WHITE, b-1, 0, rein));
        grafik.fillRect(0, 0, b, h);
        grafik.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, h-1, Color.BLACK));
        grafik.fillRect(0, 0, b, h);
        int x = Math.round(saettigung * (b-1));
        int y = Math.round((1-helligkeit) * (h-1));
        grafik.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        grafik.setColor(Color.BLACK);
        grafik.setStroke(new BasicStroke(3));
        grafik.drawOval(x-5, y-5, 10, 10);
        grafik.setColor(Color.WHITE);
        grafik.setStroke(new BasicStroke(1));
        grafik.drawOval(x-5, y-5, 10, 10);
        grafik.dispose();
    }

    private void zeichneFarbton(Graphics2D g, int b, int h) {
        if (b < 2 || h < 2) return;
        Graphics2D grafik = (Graphics2D) g.create();
        for (int x = 0; x < b; x++) {
            grafik.setColor(Color.getHSBColor(x / (float)(b-1), 1, 1));
            grafik.drawLine(x, 0, x, h-1);
        }
        int x = Math.round(farbton * (b-1));
        grafik.setColor(Color.BLACK);
        grafik.drawRect(x-3, 0, 6, h-1);
        grafik.setColor(Color.WHITE);
        grafik.drawRect(x-2, 1, 4, h-3);
        grafik.dispose();
    }

    private void mausEinrichten(JPanel flaeche, boolean istSpektrum) {
        MouseAdapter maus = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { mausFarbe(e); }
            @Override public void mouseDragged(MouseEvent e) { mausFarbe(e); }
            private void mausFarbe(MouseEvent e) {
                float x = begrenzen(e.getX() / (float)Math.max(1, flaeche.getWidth()-1));
                float y = begrenzen(e.getY() / (float)Math.max(1, flaeche.getHeight()-1));
                if (istSpektrum) {
                    saettigung = x;
                    helligkeit = 1-y;
                } else {
                    farbton = x;
                }
                farbe = Color.getHSBColor(farbton, saettigung, helligkeit);
                gueltigeEingabe = true;
                anzeigen(true, true);
            }
        };
        flaeche.addMouseListener(maus);
        flaeche.addMouseMotionListener(maus);
        flaeche.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
    }

    private float begrenzen(float wert) {
        return Math.max(0, Math.min(1, wert));
    }

    // DocumentListener reagiert auch auf Einfügen per Strg+V und Löschen.
    private void eingabenBeobachten(JTextField feld, boolean istHex) {
        feld.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { lesen(); }
            @Override public void removeUpdate(DocumentEvent e) { lesen(); }
            @Override public void changedUpdate(DocumentEvent e) { lesen(); }
            private void lesen() {
                if (aktualisiertEingaben) return;
                if (istHex) hexLesen();
                else rgbLesen();
            }
        });
        feld.addActionListener(e -> {
            if (istHex) hexLesen();
            else rgbLesen();
            if (gueltigeEingabe) anzeigen(true, true);
        });
    }

    private void hexLesen() {
        String text = hexFeld.getText().trim();
        if (text.startsWith("#")) text = text.substring(1);
        if (!text.matches("[0-9a-fA-F]{6}")) {
            eingabeFehler("HEX: 6 Zeichen nötig.");
            return;
        }
        farbeSetzen(new Color(Integer.parseInt(text, 16)), true, false);
    }

    private void rgbLesen() {
        try {
            int r = Integer.parseInt(rotFeld.getText().trim());
            int g = Integer.parseInt(gruenFeld.getText().trim());
            int b = Integer.parseInt(blauFeld.getText().trim());
            if (r < 0 || r > 255 || g < 0 || g > 255 || b < 0 || b > 255) {
                throw new NumberFormatException();
            }
            farbeSetzen(new Color(r, g, b), false, true);
        } catch (NumberFormatException e) {
            eingabeFehler("RGB: 0 bis 255 nötig.");
        }
    }

    private void farbeSetzen(Color neu, boolean rgbAnzeigen, boolean hexAnzeigen) {
        farbe = neu;
        float[] hsb = Color.RGBtoHSB(neu.getRed(), neu.getGreen(), neu.getBlue(), null);
        // Bei Grau, Weiß oder Schwarz bleibt der zuletzt gewählte Farbton erhalten.
        if (hsb[1] > 0 && hsb[2] > 0) farbton = hsb[0];
        saettigung = hsb[1];
        helligkeit = hsb[2];
        gueltigeEingabe = true;
        anzeigen(rgbAnzeigen, hexAnzeigen);
    }

    private void anzeigen(boolean rgbAnzeigen, boolean hexAnzeigen) {
        // Verhindert, dass unsere eigenen Textänderungen erneut die Listener auslösen.
        aktualisiertEingaben = true;
        try {
            if (rgbAnzeigen) {
                rotFeld.setText(String.valueOf(farbe.getRed()));
                gruenFeld.setText(String.valueOf(farbe.getGreen()));
                blauFeld.setText(String.valueOf(farbe.getBlue()));
            }
            if (hexAnzeigen) hexFeld.setText(getHexFarbe());
        } finally {
            aktualisiertEingaben = false;
        }
        farbVorschauPanel.setBackground(farbe);
        figurBild = figur.einfaerben(farbe);
        spektrum.repaint();
        tonLeiste.repaint();
        figurAnzeige.repaint();
        farbVorschauPanel.repaint();
        bestaetigenButton.setEnabled(true);
        statusLabel.setText(" ");
    }

    private void eingabeFehler(String text) {
        gueltigeEingabe = false;
        bestaetigenButton.setEnabled(false);
        statusLabel.setText(text);
    }

    private void bestaetigen() {
        if (!gueltigeEingabe) return;
        anzeigen(true, true);
        if (bestaetigungsAktion != null) {
            bestaetigungsAktion.accept(farbe);
        } else {
            statusLabel.setText("Gewählt: " + getHexFarbe());
        }
    }

    public JPanel getPanel() { return hauptPanel; }
    public Color getFarbe() { return farbe; }
    public String getHexFarbe() {
        return String.format("#%02X%02X%02X", farbe.getRed(), farbe.getGreen(), farbe.getBlue());
    }
    public void setBestaetigungsAktion(Consumer<Color> aktion) { bestaetigungsAktion = aktion; }
    public void zeigeFehler(String text) { statusLabel.setText(text); }

    /** Separater Teststart. Der eigentliche Spielstart bleibt unverändert. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FarbAuswahl auswahl = new FarbAuswahl();
            JFrame fenster = new JFrame("Farbauswahl – Test");
            fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            fenster.setContentPane(auswahl.getPanel());
            fenster.pack();
            fenster.setLocationRelativeTo(null);
            fenster.setVisible(true);
        });
    }

    // Fallback: spiegelt ausschließlich die Anordnung der vorhandenen .form.
    // IntelliJ benutzt weiterhin die von dir gestaltete Form, wenn sie kompiliert ist.
    private void formOhneCompiler() {
        hauptPanel = new JPanel(new GridLayoutManager(4, 2, new Insets(0, 0, 0, 0), -1, -1));
        platz = new JPanel(new GridLayoutManager(2, 1, new Insets(0, 0, 0, 0), -1, -1));
        hauptPanel.add(platz, new GridConstraints(0, 0, 1, 1, 0, 3, 3, 3, null, null, null));
        farbVorschauPanel = new JPanel(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        platz.add(farbVorschauPanel, new GridConstraints(1, 0, 1, 1, 0, 3, 3, 3, null, null, null));
        wähleDeineFarbe = new JLabel();
        wähleDeineFarbe.setText("");
        platz.add(wähleDeineFarbe, new GridConstraints(0, 0, 1, 1, 8, 1, 6, 0, null, new Dimension(150, -1), null));
        figurVorschauPanel = new JPanel(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        hauptPanel.add(figurVorschauPanel, new GridConstraints(0, 1, 1, 1, 0, 3, 3, 3, null, null, null));
        farbSpektrumPanel = new JPanel(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        hauptPanel.add(farbSpektrumPanel, new GridConstraints(1, 0, 1, 1, 0, 3, 3, 3, null, null, null));
        platzRGB = new JPanel(new GridLayoutManager(4, 1, new Insets(0, 0, 0, 0), -1, -1));
        hauptPanel.add(platzRGB, new GridConstraints(1, 1, 1, 1, 0, 3, 3, 3, null, null, null));
        rotFeld = new JTextField();
        platzRGB.add(rotFeld, new GridConstraints(0, 0, 1, 1, 8, 1, 6, 0, null, new Dimension(150, -1), null));
        hexFeld = new JTextField();
        platzRGB.add(hexFeld, new GridConstraints(3, 0, 1, 1, 8, 1, 6, 0, null, new Dimension(150, -1), null));
        blauFeld = new JTextField();
        platzRGB.add(blauFeld, new GridConstraints(2, 0, 1, 1, 8, 1, 6, 0, null, new Dimension(150, -1), null));
        gruenFeld = new JTextField();
        platzRGB.add(gruenFeld, new GridConstraints(1, 0, 1, 1, 8, 1, 6, 0, null, new Dimension(150, -1), null));
        farbTonPanel = new JPanel(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        hauptPanel.add(farbTonPanel, new GridConstraints(2, 0, 2, 1, 0, 3, 3, 3, null, null, null));
        bestaetigenButton = new JButton();
        bestaetigenButton.setText("Button");
        hauptPanel.add(bestaetigenButton, new GridConstraints(2, 1, 1, 1, 0, 1, 3, 0, null, null, null));
        statusLabel = new JLabel();
        statusLabel.setText("Label");
        hauptPanel.add(statusLabel, new GridConstraints(3, 1, 1, 1, 8, 0, 0, 0, null, null, null));
    }
}
