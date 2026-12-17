package my_project.model;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/**
 * Erzeugt aus einer transparenten PNG-Vorlage die farbigen Figuren für das Brett und die
 * Farbvorschau. Eine Vorlage kann für mehrere Spieler wiederverwendet werden. Die Positionen
 * verwaltet {@link my_project.zug.ZugLogik}.
 */
public class Figur {
    private final BufferedImage vorlage;

    /**
     * Lädt die Kontur aus der Ressource {@code /graphic/figure.png} für alle späteren
     * Farbvorschauen.
     *
     * @throws IllegalStateException wenn die Ressource fehlt oder sich nicht als Bild lesen lässt
     */
    public Figur() {
        URL datei = Figur.class.getResource("/graphic/figure.png");
        if (datei == null) {
            throw new IllegalStateException("figure.png fehlt im Ressourcenordner.");
        }
        try {
            vorlage = ImageIO.read(datei);
            if (vorlage == null) throw new IOException("Ungültiges PNG");
        } catch (IOException e) {
            throw new IllegalStateException("Figur konnte nicht geladen werden.", e);
        }
    }

    /**
     * Füllt die Figur zeilenweise mit der Spielerfarbe. Der Alphawert eines Pixels gibt seine
     * Deckkraft von 0 bis 255 an. In jeder Zeile reicht die Füllung vom ersten bis zum letzten
     * Pixel mit einem Alphawert von mindestens 128. Zeilen ohne solche Pixel bleiben ungefüllt.
     *
     * <p>Das Verfahren setzt pro Zeile eine zusammenhängende Figur voraus. Zuletzt wird die
     * Vorlage über die Füllung gezeichnet, damit der schwarze Rand und seine geglätteten Kanten
     * erhalten bleiben.</p>
     *
     * @param farbe Füllfarbe der Spielfigur
     * @return ein neues Bild mit farbiger Innenfläche und transparentem Außenbereich
     */
    public BufferedImage einfaerben(Color farbe) {
        int breite = vorlage.getWidth();
        int hoehe = vorlage.getHeight();
        BufferedImage bild = new BufferedImage(breite, hoehe, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = bild.createGraphics();
        g.setColor(farbe);

        // Die aktuelle Figur hat in jeder Zeile genau eine zusammenhängende Silhouette.
        for (int y = 0; y < hoehe; y++) {
            int links = breite;
            int rechts = -1;
            for (int x = 0; x < breite; x++) {
                int deckkraft = (vorlage.getRGB(x, y) >>> 24) & 255;
                if (deckkraft >= 128) {
                    if (x < links) links = x;
                    rechts = x;
                }
            }
            if (rechts >= links) {
                g.drawLine(links, y, rechts, y);
            }
        }
        // Die schwarzen Konturen und ihre Kantenglättung bleiben erhalten.
        g.drawImage(vorlage, 0, 0, null);
        g.dispose();
        return bild;
    }
}
