package my_project.view;

import my_project.model.FeldKoordinaten;
import my_project.model.Figur;
import my_project.zug.FeldGraph;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/** Nur die Grafik: ZugPanel/Server bleiben für erlaubte Züge zuständig. */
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

    public BrettAnsicht(ZugPanel zug) {
        this.zug = zug;
        brett = new ImageIcon(BrettAnsicht.class.getResource("/graphic/original.png")).getImage();
        setPreferredSize(new Dimension(650, 650));
        for (int b = 0; b < 4; b++) figurenBilder[b] = figur.einfaerben(farben[b]);
        MouseAdapter maus = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                mausX = e.getX(); mausY = e.getY();
                setCursor(Cursor.getPredefinedCursor(figurUnterMaus() >= 0
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                mausX = -1; mausY = -1;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }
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

    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    public void setSpielerfarbe(int bahn, Color farbe) {
        farben[bahn] = farbe;
        figurenBilder[bahn] = figur.einfaerben(farbe);
        repaint();
    }

    // Alle Elemente und Mauskoordinaten verwenden denselben Maßstab.
    private double massstab() {
        return Math.min(getWidth() / (double) FeldKoordinaten.BREITE,
                getHeight() / (double) FeldKoordinaten.HOEHE);
    }
    private double links() { return (getWidth() - FeldKoordinaten.BREITE * massstab()) / 2; }
    private double oben() { return (getHeight() - FeldKoordinaten.HOEHE * massstab()) / 2; }

    // Anzahl eigener Figuren auf demselben Feld, einschließlich dieser Figur.
    private int anzahlAufFeld(int bahn, int figurNummer) {
        int feld = zug.getFeld(bahn, figurNummer);
        int anzahl = 0;
        for (int f = 0; f < 4; f++) {
            if (zug.getFeld(bahn, f) == feld) anzahl++;
        }
        return anzahl;
    }

    // Platz im Stapel: in aufsteigender Figurennummer.
    private int platzAufFeld(int bahn, int figurNummer) {
        int feld = zug.getFeld(bahn, figurNummer);
        int platz = 0;
        for (int f = 0; f < figurNummer; f++) {
            if (zug.getFeld(bahn, f) == feld) platz++;
        }
        return platz;
    }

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

    private int figurY(int bahn, int f) {
        int y = felder.getY(zug.getFeld(bahn, f));
        int anzahl = anzahlAufFeld(bahn, f);
        int platz = platzAufFeld(bahn, f);
        if (anzahl == 3) return y + (platz == 0 ? -16 : 16);
        if (anzahl == 4) return y + (platz < 2 ? -16 : 16);
        return y;
    }

    private int figurBreite(int anzahl) {
        if (anzahl == 1) return 40;
        if (anzahl == 2) return 24;
        return 20;
    }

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
        // Ein besetztes Lauffeld übernimmt die Farbe seiner Figur.
        for (int b = 0; b < 4; b++) {
            g.setColor(farben[b]);
            for (int f = 0; f < 4; f++) {
                int feld = zug.getFeld(b, f);
                if (feld >= 0 && feld < 40) kreis(g, feld, 36);
            }
        }
    }

    private void kreis(Graphics2D g, int feld, int radius) {
        g.fillOval(felder.getX(feld)-radius, felder.getY(feld)-radius, 2*radius, 2*radius);
    }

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
                    new Color[]{new Color(255,215,0,0), new Color(255,200,0,nah?240:150),
                            new Color(255,160,0,nah?220:120), new Color(255,160,0,0)}));
            int r = (int)radius;
            g.fillOval(x-r, y-r, 2*r, 2*r);
            // Kontrast auf dem gelben Brett und auf hellen Spielerfarben.
            g.setColor(nah ? Color.WHITE : new Color(175,100,0,210));
            g.setStroke(new BasicStroke(nah ? 3f : 2f));
            g.drawOval(x-kontur, y-kontur, 2*kontur, 2*kontur);
        }
    }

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

    /** Nur eine Vorschau; verändert keine Figurenposition. */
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
