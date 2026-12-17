package my_project.view;

import my_project.model.FeldKoordinaten;
import my_project.model.Figur;
import my_project.view.FeldGraph;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * Zeichnet das Brett, die Figuren und die Vorschau für erlaubte Züge. {@link ZugPanel} liefert die
 * Positionen und die auswählbaren Figuren. Ein Klick wird an dieselbe Auswahl weitergegeben wie
 * ein Druck auf den Figurenknopf.
 *
 * <p>Alle Zeichnungen verwenden die Koordinaten des ursprünglichen Brettbildes. Beim Zeichnen
 * werden diese an das Fenster angepasst. Für die Trefferprüfung wird die Mausposition in die
 * Gegenrichtung umgerechnet.</p>
 */
public class BrettAnsicht extends JPanel {
    private final ZugPanel zug;
    private final FeldKoordinaten felder = new FeldKoordinaten();
    private final FeldGraph graph = new FeldGraph();
    private final Figur figur = new Figur();
    private final Image brett;
    // Testfarben, später durch die bestätigten Spielerfarben ersetzt.
    private final Color[] farben = {new Color(40,100,210), new Color(195,40,60),
            new Color(35,145,85), new Color(140,65,190)};
    private final BufferedImage[] figurenBilder = new BufferedImage[4];
    private int mausX = -1, mausY = -1;
    private double puls;
    private final Timer timer = new Timer(40, e -> {
        puls += 0.12;
        repaint();
    });

    /**
     * Lädt das Brett, erstellt pro Bahn ein eingefärbtes Figurenbild und richtet die Maussteuerung
     * ein. Eine Bewegung aktualisiert die Vorschau. Ein Linksklick fragt beim Zugpanel die
     * ausgewählte Figur an.
     *
     * @param zug gemeinsame Quelle für Spielstand und erlaubte Aktionen
     */
    public BrettAnsicht(ZugPanel zug) {
        this.zug = zug;
        brett = new ImageIcon(BrettAnsicht.class.getResource("/graphic/Original.png")).getImage();
        setPreferredSize(new Dimension(650, 650));
        for (int b = 0; b < 4; b++) figurenBilder[b] = figur.einfaerben(farben[b]);
        MouseAdapter maus = new MouseAdapter() {
            /**
             * Speichert die Mausposition und zeigt über einer auswählbaren Figur einen Handzeiger.
             *
             * @param e Bewegung im Brettbereich
             */
            @Override public void mouseMoved(MouseEvent e) {
                mausX = e.getX(); mausY = e.getY();
                setCursor(Cursor.getPredefinedCursor(figurUnterMaus() >= 0
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                repaint();
            }

            /**
             * Löscht die Mausposition, damit nach dem Verlassen keine Zugvorschau sichtbar bleibt.
             *
             * @param e Ereignis beim Verlassen der Brettansicht
             */
            @Override public void mouseExited(MouseEvent e) {
                mausX = -1; mausY = -1;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }

            /**
             * Leitet einen Linksklick auf eine auswählbare Figur an das Zugpanel weiter.
             *
             * @param e Klick mit Position und Maustaste
             */
            @Override public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                mausX = e.getX(); mausY = e.getY();
                int f = figurUnterMaus();
                if (f >= 0) zug.figurWaehlen(zug.getEigeneBahn(), f);
                repaint();
            }
        };
        addMouseListener(maus);
        addMouseMotionListener(maus);
    }

    /**
     * Startet den Timer für die pulsierende Aura, wenn Swing das Panel in die Oberfläche
     * einbindet.
     */
    @Override public void addNotify() { super.addNotify(); timer.start(); }

    /**
     * Stoppt den Timer beim Entfernen des Panels, damit kein unsichtbares Brett weiter neu
     * gezeichnet wird.
     */
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    /**
     * Speichert die Farbe und erzeugt das Figurenbild nur für die betroffene Bahn neu. Die
     * folgenden Zeichenaufrufe verwenden diese gespeicherte Kopie.
     *
     * @param bahn Index der Bahn von 0 bis 3
     * @param farbe bestätigte Spielerfarbe für Figuren und zugehörige Felder
     */
    public void setSpielerfarbe(int bahn, Color farbe) {
        farben[bahn] = farbe;
        figurenBilder[bahn] = figur.einfaerben(farbe);
        repaint();
    }

    /**
     * Vergleicht den verfügbaren Platz in Breite und Höhe. Das kleinere Verhältnis sorgt dafür,
     * dass das gesamte Brett ohne Verzerrung ins Panel passt.
     *
     * @return Skalierungsfaktor vom Originalbild zum angezeigten Brett
     */
    private double massstab() {
        return Math.min(getWidth() / (double) FeldKoordinaten.BREITE,
                getHeight() / (double) FeldKoordinaten.HOEHE);
    }

    /**
     * Ermittelt den horizontalen Rand beim Zentrieren des skalierten Bretts.
     *
     * @return Abstand zum linken Rand des Panels in Pixeln
     */
    private double links() { return (getWidth() - FeldKoordinaten.BREITE * massstab()) / 2; }

    /**
     * Ermittelt den vertikalen Rand beim Zentrieren des skalierten Bretts.
     *
     * @return Abstand zum oberen Rand des Panels in Pixeln
     */
    private double oben() { return (getHeight() - FeldKoordinaten.HOEHE * massstab()) / 2; }

    /**
     * Zählt die Figuren derselben Bahn am Standort der betrachteten Figur. Die Figur selbst zählt
     * mit.
     *
     * @param bahn Index der Bahn von 0 bis 3
     * @param figurNummer Index der betrachteten Figur von 0 bis 3
     * @return Anzahl der Figuren auf diesem Feld innerhalb der Bahn
     */
    private int anzahlAufFeld(int bahn, int figurNummer) {
        int feld = zug.getFeld(bahn, figurNummer);
        int anzahl = 0;
        for (int f = 0; f < 4; f++) {
            if (zug.getFeld(bahn, f) == feld) anzahl++;
        }
        return anzahl;
    }

    /**
     * Zählt die Figuren mit kleinerem Index auf demselben Feld. Dadurch erhalten die Figuren eines
     * Stapels beim Zeichnen und bei der Mausprüfung dieselbe feste Reihenfolge.
     *
     * @param bahn Bahn der Figur
     * @param figurNummer Index der betrachteten Figur
     * @return Platz im Stapel, beginnend bei 0
     */
    private int platzAufFeld(int bahn, int figurNummer) {
        int feld = zug.getFeld(bahn, figurNummer);
        int platz = 0;
        for (int f = 0; f < figurNummer; f++) {
            if (zug.getFeld(bahn, f) == feld) platz++;
        }
        return platz;
    }

    /**
     * Verteilt gemeinsam stehende Figuren links und rechts vom Feldmittelpunkt. Bei drei Figuren
     * bleibt die obere Figur horizontal zentriert.
     *
     * @param bahn Bahn der Figur
     * @param f Figurenindex innerhalb der Bahn
     * @return x-Koordinate des Figurenmittelpunkts im Originalbild
     */
    private int figurX(int bahn, int f) {
        int x = felder.getX(zug.getFeld(bahn, f));
        int anzahl = anzahlAufFeld(bahn, f);
        int platz = platzAufFeld(bahn, f);
        if (anzahl == 2) return x + (platz == 0 ? -15 : 15);
        if (anzahl == 3 && platz == 0) return x;
        if (anzahl == 3) return x + (platz == 1 ? -13 : 13);
        if (anzahl == 4) return x + (platz % 2 == 0 ? -13 : 13);
        return x;
    }

    /**
     * Verteilt drei Figuren auf eine obere und zwei untere Positionen. Bei vier Figuren entstehen
     * zwei Reihen. Eine oder zwei Figuren bleiben auf Höhe des Feldmittelpunkts.
     *
     * @param bahn Bahn der Figur
     * @param f Figurenindex innerhalb der Bahn
     * @return y-Koordinate des Figurenmittelpunkts im Originalbild
     */
    private int figurY(int bahn, int f) {
        int y = felder.getY(zug.getFeld(bahn, f));
        int anzahl = anzahlAufFeld(bahn, f);
        int platz = platzAufFeld(bahn, f);
        if (anzahl == 3) return y + (platz == 0 ? -16 : 16);
        if (anzahl == 4) return y + (platz < 2 ? -16 : 16);
        return y;
    }

    /**
     * Verkleinert die Figuren abhängig davon, wie viele sich ein Feld teilen.
     *
     * @param anzahl Anzahl der Figuren auf dem Feld von 1 bis 4
     * @return Breite einer Figur im Originalmaßstab in Pixeln
     */
    private int figurBreite(int anzahl) {
        if (anzahl == 1) return 40;
        if (anzahl == 2) return 24;
        return 20;
    }

    /**
     * Rechnet die Mausposition durch Abziehen der Ränder und Teilen durch den Maßstab in
     * Brettkoordinaten zurück. Für einzelne Figuren gilt ein Radius von 40, für gestapelte Figuren
     * von 20 Bildpunkten. Der Vergleich der quadrierten Abstände spart die Quadratwurzel.
     *
     * <p>Erst nach der Suche wird die nächste eigene Figur auf Beweglichkeit geprüft. So löst ein
     * Klick auf eine gesperrte Figur keine Bewegung der Nachbarfigur aus.</p>
     *
     * @return Index der nächstgelegenen eigenen Figur im Treffbereich, falls sie beweglich ist,
     *     andernfalls {@code -1}
     */
    private int figurUnterMaus() {
        int bahn = zug.getEigeneBahn();
        if (bahn < 0 || mausX < 0 || mausY < 0 || massstab() <= 0) return -1;
        double x = (mausX - links()) / massstab();
        double y = (mausY - oben()) / massstab();
        int naechste = -1;
        double abstand = Double.MAX_VALUE;
        for (int f = 0; f < 4; f++) {
            if (zug.getFeld(bahn, f) < 0) continue;
            int radius = anzahlAufFeld(bahn, f) == 1 ? 40 : 20;
            double dx = x - figurX(bahn, f), dy = y - figurY(bahn, f);
            double d = dx*dx + dy*dy;
            if (d <= radius*radius && d < abstand) { abstand = d; naechste = f; }
        }
        // Eine gesperrte Figur darf nicht versehentlich ihren Nachbarn auslösen.
        return naechste >= 0 && zug.istFigurBewegbar(bahn, naechste) ? naechste : -1;
    }

    /**
     * Zentriert und skaliert eine Kopie des Zeichenwerkzeugs. Zuerst werden die Feldfarben hinter
     * die transparenten Öffnungen des Brettbildes gelegt. Darüber folgen Auren, Figuren und
     * zuletzt die Punkte der Zugvorschau.
     *
     * @param g von Swing bereitgestelltes Zeichenwerkzeug
     */
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (massstab() <= 0) return;
        Graphics2D grafik = (Graphics2D) g.create();
        grafik.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        grafik.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        grafik.translate(links(), oben());
        grafik.scale(massstab(), massstab());
        grafik.setColor(Color.WHITE);
        grafik.fillRect(0, 0, FeldKoordinaten.BREITE, FeldKoordinaten.HOEHE);
        zeichneFeldfarben(grafik);
        grafik.drawImage(brett, 0, 0, this);
        int hover = figurUnterMaus();
        zeichneAuren(grafik, hover);
        zeichneFiguren(grafik);
        zeichneVorschau(grafik, hover);
        grafik.dispose();
    }

    /**
     * Färbt für jede belegte Bahn den Start, die vier Hausplätze und die vier Zielfelder.
     * Gewöhnliche Lauffelder behalten auch unter einer Figur den weißen Hintergrund.
     *
     * @param g bereits an das Brett angepasstes Zeichenwerkzeug
     */
    private void zeichneFeldfarben(Graphics2D g) {
        for (int b = 0; b < 4; b++) {
            if (zug.getFeld(b, 0) < 0) continue;
            g.setColor(farben[b]);
            kreis(g, FeldGraph.start(b), 36);
            for (int f = 0; f < 4; f++) {
                kreis(g, FeldGraph.haus(b, f), 28);
                kreis(g, FeldGraph.ziel(b, f), 28);
            }
        }
        // Normale Lauffelder bleiben unabhängig von der Figurenposition weiß.
    }

    /**
     * Verschiebt den Feldmittelpunkt um den Radius nach links und oben. So erhält {@code fillOval}
     * die linke obere Ecke und als Breite und Höhe jeweils den Durchmesser.
     *
     * @param g Zeichenwerkzeug mit der gewünschten Füllfarbe
     * @param feld Feldnummer im Brettgraphen
     * @param radius Kreisradius im Originalmaßstab
     */
    private void kreis(Graphics2D g, int feld, int radius) {
        g.fillOval(felder.getX(feld)-radius, felder.getY(feld)-radius, 2*radius, 2*radius);
    }

    /**
     * Markiert nur bewegliche eigene Figuren. Ein radialer Farbverlauf lässt den Ring zur Mitte
     * und nach außen auslaufen. Der Sinus verändert den Radius um bis zu zwei Bildpunkte. In
     * Mausnähe steigen die Deckkraft des Rings und die Stärke der dann weißen Kontur.
     *
     * @param g Zeichenwerkzeug in Brettkoordinaten
     * @param hover Index der Figur unter dem Mauszeiger oder {@code -1}
     */
    private void zeichneAuren(Graphics2D g, int hover) {
        int b = zug.getEigeneBahn();
        if (b < 0) return;
        for (int f = 0; f < 4; f++) {
            int feld = zug.getFeld(b, f);
            if (feld < 0 || !zug.istFigurBewegbar(b, f)) continue;
            int x = figurX(b, f), y = figurY(b, f);
            int anzahl = anzahlAufFeld(b, f);
            int kontur = anzahl == 1 ? 32 : (anzahl == 2 ? 19 : 16);
            float radius = (float)(kontur + (anzahl == 1 ? 7 : 4) + 2 * Math.sin(puls));
            boolean nah = f == hover;
            g.setPaint(new RadialGradientPaint(x, y, radius,
                    new float[]{0f, .55f, .82f, 1f},
                    new Color[]{new Color(0,215,100,0), new Color(0,200,100,nah?240:150),
                            new Color(100,160,0,nah?220:120), new Color(255,160,0,0)}));
            int r = (int)radius;
            g.fillOval(x-r, y-r, 2*r, 2*r);
            // Kontrast auf dem gelben Brett und auf hellen Spielerfarben.
            g.setColor(nah ? Color.WHITE : new Color(94, 203, 87,210));
            g.setStroke(new BasicStroke(nah ? 3f : 2f));
            g.drawOval(x-kontur, y-kontur, 2*kontur, 2*kontur);
        }
    }

    /**
     * Zeichnet die vorbereiteten Figurenbilder auf den belegten Bahnen. Bei einem Stapel werden
     * Größe und Mittelpunkt je Figur angepasst, damit alle Figuren einzeln erkennbar bleiben.
     *
     * @param g Zeichenwerkzeug in Brettkoordinaten
     */
    private void zeichneFiguren(Graphics2D g) {
        for (int b = 0; b < 4; b++) {
            for (int f = 0; f < 4; f++) {
                int feld = zug.getFeld(b, f);
                if (feld < 0) continue;
                int breite = figurBreite(anzahlAufFeld(b, f));
                int hoehe = breite * 3 / 2;
                g.drawImage(figurenBilder[b], figurX(b, f)-breite/2,
                        figurY(b, f)-hoehe/2, breite, hoehe, this);
            }
        }
    }

    /**
     * Berechnet den Weg einer freigegebenen Figur, ohne den Spielstand zu verändern. Die aktuelle
     * Position gehört nicht zum Ergebnis, das Landefeld schon. Bei einer Fünf auf dem Rundweg
     * enthält die Vorschau fünf Felder. Beim Heraussetzen mit einer Sechs zeigt sie nur den Start.
     *
     * @param bahn Index der betrachteten Bahn
     * @param figurNummer Index der Figur von 0 bis 3
     * @return Feldnummern in Laufrichtung oder ein leeres Array, wenn kein gültiger Weg angezeigt
     *     werden kann
     */
    public int[] getVorschau(int bahn, int figurNummer) {
        if (!zug.istFigurBewegbar(bahn, figurNummer)) return new int[0];
        int feld = zug.getFeld(bahn, figurNummer);
        int augen = zug.getAugenzahl();
        if (feld < 0 || augen < 1 || augen > 6) return new int[0];
        int schritte = feld >= 56 ? 1 : augen;
        int[] weg = new int[schritte];
        for (int i = 0; i < schritte; i++) {
            feld = graph.weiter(feld, bahn);
            if (feld < 0) return new int[0];
            weg[i] = feld;
        }
        return weg;
    }

    /**
     * Markiert jedes Feld des möglichen Weges mit einem grau gefüllten, weiß umrandeten Punkt. Der
     * größere letzte Punkt kennzeichnet die Landeposition.
     *
     * @param g Zeichenwerkzeug in Brettkoordinaten
     * @param hover Index der gewählten Figur oder {@code -1} für keine Vorschau
     */
    private void zeichneVorschau(Graphics2D g, int hover) {
        if (hover < 0) return;
        int[] weg = getVorschau(zug.getEigeneBahn(), hover);
        for (int i = 0; i < weg.length; i++) {
            int radius = i == weg.length-1 ? 10 : 6;
            g.setColor(Color.WHITE);
            kreis(g, weg[i], radius+2);
            g.setColor(new Color(95, 95, 95, 220));
            kreis(g, weg[i], radius);
        }
    }
}