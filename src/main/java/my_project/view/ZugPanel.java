package my_project.view;

import javax.swing.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.Function;

/** Nur der Würfel und die Auswahl der eigenen Figuren. Das Brett bleibt separat. */
public class ZugPanel extends JPanel {
    private Consumer<String> senden;
    private boolean lokal;
    private JLabel hinweis = new JLabel("Warte auf den Zugstand …");
    private JLabel wurf = new JLabel("Noch kein Wurf");
    private JButton wuerfel = new JButton("Würfeln");
    private JButton[] figuren = new JButton[4];
    private int[] positionen = new int[16];
    private long stand = -1;
    private int eigeneBahn = -1;
    private int augenzahl;
    private Runnable beiAenderung = () -> {};
    private int gewinner = -1;

    // Online schickt der Client die Anfrage. Die Antwort kommt später über empfangen().
    public ZugPanel(Consumer<String> senden) {
        this.senden = senden;
        lokal = false;
        aufbauen();
    }

    /** Lokale Antworten kommen direkt auf dem Swing-Thread, ohne Netzwerk. */
    private ZugPanel(Function<String, String> ausfuehren) {
        senden = befehl -> {
            String antwort = ausfuehren.apply(befehl);
            anzeigen(antwort);
        };
        lokal = true;
        aufbauen();
    }

    public static ZugPanel lokal(Function<String, String> ausfuehren) {
        return new ZugPanel(ausfuehren);
    }

    public boolean istLokal() { return lokal; }

    // Bei zwei Spielern ist die zweite besetzte Bahn die gegenüberliegende Bahn 3.
    int spielerNummer(int bahn) {
        int nummer = 0;
        for (int b = 0; b <= bahn; b++) {
            if (getFeld(b, 0) != -1) nummer++;
        }
        return nummer;
    }

    private void aufbauen() {
        // Feld 0 ist ein echtes Spielfeld. -1 bedeutet noch keine Position.
        for (int i = 0; i < positionen.length; i++) {
            positionen[i] = -1;
        }
        setLayout(new GridLayout(0, 1, 0, 5));
        add(hinweis);
        wurf.setIconTextGap(12);
        add(wurf);
        add(wuerfel);
        wuerfel.addActionListener(e -> anfragen("ZUG:W:" + stand));
        for (int figur = 0; figur < 4; figur++) {
            figuren[figur] = figurButton(figur);
            add(figuren[figur]);
        }
        sperren();
    }

    private JButton figurButton(int nummer) {
        JButton button = new JButton("Figur " + (nummer + 1));
        button.addActionListener(e -> anfragen("ZUG:F:" + stand + ":" + nummer));
        return button;
    }

    public int getEigeneBahn() { return eigeneBahn; }
    public long getStand() { return stand; }

    public void standAnfordern() { senden.accept("ZUG:STATUS"); }

    private void sperren() {
        wuerfel.setEnabled(false);
        for (JButton figur : figuren) {
            figur.setEnabled(false);
        }
    }

    private void anfragen(String befehl) {
        sperren();
        beiAenderung.run(); // Aura und Vorschau sofort entfernen.
        senden.accept(befehl);
    }

    /** Für Klicks auf die Figuren des Partner-Moduls. Auf dem Swing-Thread aufrufen. */
    public boolean figurWaehlen(int bahn, int figur) {
        if (bahn != eigeneBahn || figur < 0 || figur >= 4 || !figuren[figur].isEnabled()) {
            return false;
        }
        figuren[figur].doClick(0);
        return true;
    }

    public int getAugenzahl() { return augenzahl; }

    public boolean istFigurBewegbar(int bahn, int figur) {
        return bahn == eigeneBahn && figur >= 0 && figur < 4
                && figuren[figur].isEnabled();
    }

    public int getFeld(int bahn, int figur) {
        if (bahn < 0 || bahn > 3 || figur < 0 || figur > 3) {
            return -1;
        }
        return positionen[4 * bahn + figur];
    }

    public void beiAenderung(Runnable aktion) { beiAenderung = aktion; }

    public boolean empfangen(String text) {
        if (!text.startsWith("ZUG:S:")) {
            return false;
        }
        // Swing darf die Buttons nur auf dem Oberflächen-Thread verändern.
        SwingUtilities.invokeLater(() -> anzeigen(text));
        return true;
    }

    // Die Reihenfolge steht in ZugPartie.standFuer().
    private void anzeigen(String text) {
        String[] daten = text.split("[:]", -1);
        if (daten.length != 11) {
            return;
        }

        try {
            long neuerStand = Long.parseLong(daten[2]);
            int bahn = Integer.parseInt(daten[3]);
            int dran = Integer.parseInt(daten[4]);
            int zuletzt = Integer.parseInt(daten[5]);
            int augen = Integer.parseInt(daten[6]);
            int versuch = Integer.parseInt(daten[7]);
            String aktionen = daten[8];
            int neuerGewinner = Integer.parseInt(daten[10]);

            if (neuerStand < stand || bahn < 0 || bahn > 3) {
                return;
            }
            if (dran < -1 || dran > 3 || zuletzt < -1 || zuletzt > 3) {
                return;
            }
            if (augen < 0 || augen > 6 || !positionenLesen(daten[9])) {
                return;
            }

            stand = neuerStand;
            gewinner = neuerGewinner;
            eigeneBahn = bahn;
            augenzahl = augen;
            buttonsAktualisieren(dran, aktionen);
            hinweisAnzeigen(dran, versuch, augen);
            wurfAnzeigen(zuletzt, augen, dran == zuletzt && versuch > 0);
            beiAenderung.run();
        } catch (NumberFormatException fehler) {
            // Bei einer fehlerhaften Nachricht bleibt der bisherige Stand erhalten.
        }
    }

    private boolean positionenLesen(String text) {
        String[] felder = text.split(",", -1);
        if (felder.length != 16) {
            return false;
        }
        int[] neu = new int[16];
        for (int i = 0; i < 16; i++) {
            neu[i] = Integer.parseInt(felder[i]);
            if (neu[i] < -1 || neu[i] > 71) {
                return false;
            }
        }
        // Erst nach vollständiger Prüfung die alten Positionen ersetzen.
        positionen = neu;
        return true;
    }

    private void buttonsAktualisieren(int dran, String aktionen) {
        boolean meinZug = dran == eigeneBahn;
        wuerfel.setEnabled(meinZug && aktionen.equals("W"));
        for (int figur = 0; figur < 4; figur++) {
            boolean erlaubt = aktionen.contains(String.valueOf(figur));
            figuren[figur].setEnabled(meinZug && erlaubt);
            String ort = feldname(getFeld(eigeneBahn, figur));
            figuren[figur].setText("Figur " + (figur + 1) + " · " + ort);
        }
    }

    private void hinweisAnzeigen(int dran, int versuch, int augen) {
        if (dran == -1) {
            hinweis.setText("Keine weiteren Züge freigegeben");
        } else if (dran != eigeneBahn) {
            hinweis.setText("Bahn " + (dran + 1) + " ist am Zug");
        } else if (!wuerfel.isEnabled()) {
            hinweis.setText("Wähle eine Figur");
        } else if (versuch > 0) {
            hinweis.setText("Noch einmal würfeln · Versuch " + (versuch + 1) + " von 3");
        } else if (augen == 6) {
            hinweis.setText("Du darfst noch einmal würfeln.");
        } else if (lokal) {
            hinweis.setText("Bitte würfeln");
        } else {
            hinweis.setText("Du bist am Zug");
        }
    }

    // Nach dem Ziehen wird der Versuch auf 0 gesetzt. Die alte Zahl bleibt
    // im Spielstand, zählt aber nicht mehr als neuer Wurf.
    private void wurfAnzeigen(int zuletzt, int augen, boolean aktuell) {
        if (zuletzt == -1 || augen == 0) {
            wurf.setIcon(null);
            wurf.setText("Noch kein Wurf");
            return;
        }

        String name = "Bahn " + (zuletzt + 1);
        if (lokal) {
            name = "Spieler " + spielerNummer(zuletzt);
        }

        if (aktuell) {
            wurf.setForeground(new Color(18, 68, 130));
            wurf.setFont(hinweis.getFont().deriveFont(Font.BOLD, 18f));
            wurf.setText(name + " hat eine " + augen + " gewürfelt");
        } else {
            wurf.setForeground(new Color(82, 91, 104));
            wurf.setFont(hinweis.getFont().deriveFont(Font.PLAIN, 15f));
            wurf.setText("Letzter Wurf von " + name + " · " + augen);
        }
        wurf.setIcon(wuerfelBild(augen, wurf.getForeground()));
    }

    // Die Punkte entstehen direkt in Java. Dafür braucht ihr keine Bilddateien.
    private ImageIcon wuerfelBild(int augen, Color farbe) {
        BufferedImage bild = new BufferedImage(44, 44, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = bild.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(farbe);
        g.fillRoundRect(0, 0, 44, 44, 12, 12);
        g.setColor(Color.WHITE);

        // 1, 3 und 5 haben einen Punkt in der Mitte.
        if (augen % 2 == 1) {
            g.fillOval(18, 18, 8, 8);
        }
        if (augen >= 2) {
            g.fillOval(6, 6, 8, 8);
            g.fillOval(30, 30, 8, 8);
        }
        if (augen >= 4) {
            g.fillOval(30, 6, 8, 8);
            g.fillOval(6, 30, 8, 8);
        }
        if (augen == 6) {
            g.fillOval(6, 18, 8, 8);
            g.fillOval(30, 18, 8, 8);
        }
        g.dispose();
        return new ImageIcon(bild);
    }

    public static String feldname(int id) {
        if (id < 0) return "–";
        if (id < 40) return "Feld " + id;
        if (id < 56) return "Ziel " + (char) ('a' + (id - 40) % 4);
        return "Haus " + ((id - 56) % 4 + 1);
    }
}