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

/**
 * Verbindet die grafische Farbauswahl mit den RGB-Feldern, dem HEX-Feld und der Figurenvorschau.
 * Alle zeigen dieselbe Farbe. RGB beschreibt die Anteile von Rot, Grün und Blau als Zahlen von 0
 * bis 255. HEX schreibt jeden Anteil mit zwei Hexadezimalstellen. So entspricht {@code #FF8000}
 * den RGB-Werten 255, 128 und 0.
 *
 * <p>Für die Maussteuerung verwendet die Klasse HSB. Der Farbton (Hue) bestimmt die Grundfarbe,
 * die Sättigung (Saturation) ihre Intensität. Die Helligkeit (Brightness) reicht von Schwarz bis
 * zur hellsten Variante des gewählten Tons. Alle drei Werte liegen zwischen 0 und 1. Die Leiste
 * steuert den Farbton, das große Farbfeld die beiden anderen Werte.</p>
 *
 * <p>Die Vorschau folgt jeder gültigen Eingabe. Erst {@link #bestaetigen()} gibt die Auswahl an
 * den Spielablauf weiter. Ob eine andere Person die Farbe bereits belegt hat, prüft die lokale
 * Spielsteuerung oder der Server.</p>
 */
public class FarbAuswahl {
    // Diese Komponenten sind in FarbAuswahl.form an die gleichnamigen Felder gebunden.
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
    /** Unterscheidet programmgesteuerte Textänderungen von Eingaben des Spielers. */
    private boolean aktualisiertEingaben;
    /** Gibt an, ob die letzte Eingabe als Farbe übernommen werden konnte. */
    private boolean gueltigeEingabe = true;
    private Consumer<Color> bestaetigungsAktion;

    /**
     * Verbindet die durch {@code FarbAuswahl.form} angelegten Swing-Komponenten mit den
     * Zeichenflächen und Eingabeereignissen. Zum Schluss übernimmt die Vorschau die
     * voreingestellte Farbe. Die gebundenen Komponenten müssen beim Aufruf bereits von IntelliJ
     * initialisiert sein.
     */
    public FarbAuswahl() {
        // Ersetzt leere oder voreingestellte Beschriftungen der Formularfelder.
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

    /**
     * Setzt drei selbst gezeichnete Panels in die Platzhalter des Formulars ein. Das Spektrum und
     * die Farbtonleiste reagieren auf die Maus. Die Figurenvorschau verwendet den kleineren der
     * beiden möglichen Skalierungsfaktoren, damit die ganze Figur mit unveränderten Proportionen
     * sichtbar bleibt.
     */
    private void grafikenEinrichten() {
        spektrum = new JPanel() {
            /**
             * Zeichnet das Spektrum für die aktuelle Größe des Panels.
             *
             * @param g von Swing bereitgestellte Zeichenfläche
             */
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                zeichneSpektrum((Graphics2D) g, getWidth(), getHeight());
            }
        };
        spektrum.setPreferredSize(new Dimension(275, 235));
        farbSpektrumPanel.setLayout(new BorderLayout());
        farbSpektrumPanel.add(spektrum, BorderLayout.CENTER);

        tonLeiste = new JPanel() {
            /**
             * Zeichnet die Farbtonleiste und markiert die gewählte Position.
             *
             * @param g von Swing bereitgestellte Zeichenfläche
             */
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
            /**
             * Skaliert die eingefärbte Figur proportional und zentriert sie mit etwas Abstand zum
             * Rand.
             *
             * @param g von Swing bereitgestellte Zeichenfläche
             */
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

    /**
     * Zeichnet die Auswahlfläche aus zwei übereinanderliegenden Farbverläufen. Der erste verläuft
     * von Weiß zur reinen Farbe. Darüber liegt ein schwarzer Verlauf, dessen Deckkraft nach unten
     * zunimmt. So nimmt nach rechts die Sättigung zu und nach unten die Helligkeit ab.
     *
     * <p>Die Markierung verwendet dieselbe Zuordnung wie die Maus. Bei voller Helligkeit liegt sie
     * oben, weil die y-Koordinate auf dem Bildschirm nach unten wächst.</p>
     *
     * @param g Zeichenfläche des Spektrums
     * @param b Breite des Panels in Pixeln
     * @param h Höhe des Panels in Pixeln
     */
    private void zeichneSpektrum(Graphics2D g, int b, int h) {
        if (b < 2 || h < 2) return;
        Graphics2D grafik = (Graphics2D) g.create();
        Color rein = Color.getHSBColor(farbton, 1, 1);
        grafik.setPaint(
                new GradientPaint(
                        0, 0, Color.WHITE,
                        b-1, 0, rein
                )
        );
        grafik.fillRect(0, 0, b, h);

        grafik.setPaint(
                new GradientPaint(
                        0, 0, new Color(0, 0, 0, 0),
                        0, h-1, Color.BLACK
                )
        );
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

    /**
     * Zeichnet für jede Spalte einen Farbton bei voller Sättigung und Helligkeit. Durch die
     * Division durch {@code b - 1} entspricht die erste Spalte dem Wert 0 und die letzte dem Wert
     * 1. Der Rahmen markiert den gewählten Farbton.
     *
     * @param g Zeichenfläche der Farbtonleiste
     * @param b Breite der Leiste in Pixeln
     * @param h Höhe der Leiste in Pixeln
     */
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

    /**
     * Verwendet dieselbe Berechnung beim Drücken und Ziehen der Maus. Auf der Leiste bestimmt die
     * horizontale Position den Farbton. Im Spektrum bestimmt sie die Sättigung, während die
     * vertikale Position die Helligkeit steuert.
     *
     * <p>Ein Klick ganz rechts oben im Spektrum ergibt volle Sättigung und volle Helligkeit. Unten
     * ist die Helligkeit 0, denn sie wird als {@code 1 - y} aus der relativen Höhe berechnet.</p>
     *
     * @param flaeche Panel, auf dem die Mausbewegungen ausgewertet werden
     * @param istSpektrum {@code true} für das zweidimensionale Farbfeld, {@code false} für die
     *     Farbtonleiste
     */
    private void mausEinrichten(JPanel flaeche, boolean istSpektrum) {
        MouseAdapter maus = new MouseAdapter() {
            /**
             * Übernimmt die angeklickte Farbe sofort.
             *
             * @param e Mausereignis mit der Position beim Drücken
             */
            @Override public void mousePressed(MouseEvent e) { mausFarbe(e); }

            /**
             * Aktualisiert die Farbvorschau beim Ziehen mit gedrückter Maustaste.
             *
             * @param e Mausereignis mit der aktuellen Position
             */
            @Override public void mouseDragged(MouseEvent e) { mausFarbe(e); }

            /**
             * Rechnet Pixelkoordinaten in Werte zwischen 0 und 1 um. Der Nenner ist mindestens 1,
             * damit auch bei sehr kleinen Panels keine Division durch null entsteht. Anschließend
             * wird die HSB-Farbe in die Textfelder und Vorschauen übernommen.
             *
             * @param e Position relativ zur jeweiligen Zeichenfläche
             */
            private void mausFarbe(MouseEvent e) {
                float x = begrenzen(
                        e.getX() / (float)Math.max(1, flaeche.getWidth()-1));
                float y = begrenzen(
                        e.getY() / (float)Math.max(1, flaeche.getHeight()-1));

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

    /**
     * Begrenzt einen relativen Mauswert beim Ziehen über den Rand des Panels hinaus.
     *
     * @param wert berechneter Anteil entlang einer Achse
     * @return Wert zwischen 0 und 1, außerhalb davon der jeweils nächstgelegene Grenzwert
     */
    private float begrenzen(float wert) {
        return Math.max(0, Math.min(1, wert));
    }

    /**
     * Reagiert über das Textdokument auf Tippen, Einfügen und Löschen. Bei einem RGB-Feld werden
     * immer alle drei Kanäle gemeinsam gelesen. Während der Eingabe bleibt das gerade bearbeitete
     * Feld unangetastet. Die Eingabetaste bringt anschließend alle gültigen Werte ins einheitliche
     * Format.
     *
     * @param feld zu überwachendes Eingabefeld
     * @param istHex {@code true} für den HEX-Code, {@code false} für einen RGB-Kanal
     */
    private void eingabenBeobachten(JTextField feld, boolean istHex) {
        feld.getDocument().addDocumentListener(new DocumentListener() {
            /**
             * Prüft den Feldinhalt nach dem Tippen oder Einfügen von Text.
             *
             * @param e Änderung am Dokument des Eingabefelds
             */
            @Override public void insertUpdate(DocumentEvent e) { lesen(); }

            /**
             * Prüft die Eingabe nach dem Löschen, auch wenn das Feld dabei leer wird.
             *
             * @param e Änderung am Dokument des Eingabefelds
             */
            @Override public void removeUpdate(DocumentEvent e) { lesen(); }

            /**
             * Verwendet bei Änderungen der Textattribute dieselbe Prüfung wie bei Texteingaben.
             *
             * @param e Änderung der Dokumentattribute
             */
            @Override public void changedUpdate(DocumentEvent e) { lesen(); }

            /**
             * Ignoriert Änderungen, die {@link FarbAuswahl#anzeigen(boolean, boolean)} selbst
             * ausgelöst hat. Damit führt das Aktualisieren eines Textfelds nicht zurück in die
             * Eingabeprüfung.
             */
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

    /**
     * Akzeptiert sechs Hexadezimalstellen mit oder ohne führendes {@code #}. Die Basis 16 in
     * {@code Integer.parseInt} fasst die drei Farbanteile zu einer Zahl zusammen. Bei einer
     * gültigen Eingabe werden die RGB-Felder aktualisiert. Der eingetippte HEX-Text bleibt während
     * der Bearbeitung erhalten.
     */
    private void hexLesen() {
        String text = hexFeld.getText().trim();
        if (text.startsWith("#")) text = text.substring(1);

        if (!text.matches("[0-9a-fA-F]{6}")) {
            eingabeFehler("HEX: 6 Zeichen nötig.");
            return;
        }
        farbeSetzen(new Color(Integer.parseInt(text, 16)),
                true, false);
    }

    /**
     * Liest Rot, Grün und Blau als ganze Zahlen. Jeder Wert muss zwischen 0 und 255 liegen. Eine
     * unvollständige Eingabe sperrt die Bestätigung. Bei drei gültigen Werten werden der HEX-Code
     * und die Vorschau aktualisiert.
     */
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

    /**
     * Übernimmt eine gültige Farbe und berechnet aus ihren RGB-Anteilen die Positionen der
     * HSB-Markierungen. Grau, Weiß und Schwarz haben keinen eindeutigen Farbton. Die Leiste behält
     * deshalb den zuletzt gewählten Ton, damit er beim Erhöhen der Sättigung wieder zur Verfügung
     * steht.
     *
     * @param neu neue Farbe aus der Eingabe oder der Voreinstellung
     * @param rgbAnzeigen ob die drei RGB-Texte neu geschrieben werden sollen
     * @param hexAnzeigen ob das HEX-Feld neu geschrieben werden soll
     */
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

    /**
     * Gleicht die gewünschten Eingabefelder und beide Vorschauen mit der aktuellen Farbe ab. Auch
     * ein Aufruf von {@code setText} löst Textänderungen aus. Solange {@code aktualisiertEingaben}
     * gesetzt ist, ignoriert der Listener diese Änderungen. Der {@code finally}-Block hebt die
     * Sperre auch bei einem Fehler wieder auf.
     *
     * <p>Anschließend wird die Figur einmal neu eingefärbt. Beim nächsten Zeichnen kann das Panel
     * das fertige Bild direkt verwenden.</p>
     *
     * @param rgbAnzeigen {@code true}, um Rot, Grün und Blau einzutragen
     * @param hexAnzeigen {@code true}, um die Farbe als {@code #RRGGBB} einzutragen
     */
    private void anzeigen(boolean rgbAnzeigen, boolean hexAnzeigen) {
        // Die Listener ignorieren Textänderungen, die diese Methode selbst auslöst.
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

    /**
     * Sperrt die Bestätigung bis zur nächsten gültigen Eingabe. Die Vorschau behält die letzte
     * gültige Farbe.
     *
     * @param text Hinweis zum fehlerhaften Eingabeformat
     */
    private void eingabeFehler(String text) {
        gueltigeEingabe = false;
        bestaetigenButton.setEnabled(false);
        statusLabel.setText(text);
    }

    /**
     * Vereinheitlicht nach erfolgreicher Prüfung die Eingaben und übergibt die Farbe an die
     * registrierte Aktion. Ohne hinterlegte Aktion erscheint der gewählte HEX-Code im Statusfeld.
     */
    private void bestaetigen() {
        if (!gueltigeEingabe) return;
        anzeigen(true, true);
        if (bestaetigungsAktion != null) {
            bestaetigungsAktion.accept(farbe);
        } else {
            statusLabel.setText("Gewählt: " + getHexFarbe());
        }
    }

    /**
     * Stellt das vollständige Formular für den Einbau in das Fenster bereit.
     *
     * @return Hauptpanel der Farbauswahl
     */
    public JPanel getPanel() { return hauptPanel; }

    /**
     * Liefert auch während einer unvollständigen Texteingabe die zuletzt gültige Auswahl.
     *
     * @return aktuelle Farbe der Vorschau
     */
    public Color getFarbe() { return farbe; }

    /**
     * Formatiert Rot, Grün und Blau in dieser Reihenfolge als HEX-Code. {@code %02X} schreibt
     * jeden Wert mit Großbuchstaben und bei Bedarf einer führenden Null. Aus den RGB-Werten 0, 15
     * und 255 wird so {@code #000FFF}.
     *
     * @return sieben Zeichen im Format {@code #RRGGBB}
     */
    public String getHexFarbe() {
        return String.format(
                "#%02X%02X%02X",
                farbe.getRed(),
                farbe.getGreen(),
                farbe.getBlue());
    }

    /**
     * Hinterlegt die Aktion für eine gültige Bestätigung. So kann dasselbe Formular lokal zur
     * nächsten Person wechseln oder die Farbe an den Server senden.
     *
     * @param aktion Empfänger der gewählten Farbe oder {@code null} für die reine Statusanzeige
     */
    public void setBestaetigungsAktion(Consumer<Color> aktion) { bestaetigungsAktion = aktion; }

    /**
     * Schreibt eine Rückmeldung des Spielablaufs in die Statuszeile, etwa bei einer bereits
     * vergebenen Farbe. Die Gültigkeit der Eingabefelder bleibt dabei erhalten.
     *
     * @param text anzuzeigende Meldung
     */
    public void zeigeFehler(String text) { statusLabel.setText(text); }
}
