package my_project.view;

import javax.swing.*;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Function;

/** Nur der Würfel und die Auswahl der eigenen Figuren. Das Brett bleibt separat. */
public final class ZugPanel extends JPanel {
    private final Consumer<String> senden;
    private final boolean lokal;
    private final JLabel hinweis = new JLabel("Warte auf den Zugstand …");
    private final JLabel wurf = new JLabel("Noch kein Wurf");
    private final JButton wuerfel = new JButton("Würfeln");
    private final JButton[] figuren = new JButton[4];
    private final int[] positionen = new int[16];
    private long stand = -1;
    private int eigeneBahn = -1;
    private Runnable beiAenderung = () -> {};

    public ZugPanel(Consumer<String> senden) {
        this.senden = senden;
        lokal = false;
        aufbauen();
    }

    /** Lokale Antworten kommen direkt auf dem Swing-Thread, ohne Netzwerk. */
    private ZugPanel(Function<String, String> ausfuehren) {
        senden = befehl -> anzeigen(ausfuehren.apply(befehl));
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
        Arrays.fill(positionen, -1);
        setLayout(new GridLayout(0, 1, 0, 5));
        add(hinweis);
        add(wurf);
        add(wuerfel);
        wuerfel.addActionListener(e -> anfragen("ZUG|W|" + stand));
        for (int i = 0; i < 4; i++) {
            final int nummer = i;
            figuren[i] = new JButton("Figur " + (i + 1));
            figuren[i].addActionListener(e -> anfragen("ZUG|F|" + stand + "|" + nummer));
            add(figuren[i]);
        }
        sperren();
    }

    public int getEigeneBahn() { return eigeneBahn; }
    public long getStand() { return stand; }

    public void standAnfordern() { senden.accept("ZUG|STATUS"); }

    private void sperren() {
        wuerfel.setEnabled(false);
        for (JButton figur : figuren) figur.setEnabled(false);
    }

    private void anfragen(String befehl) {
        sperren();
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

    public int getFeld(int bahn, int figur) {
        if (bahn < 0 || bahn > 3 || figur < 0 || figur > 3) return -1;
        return positionen[4 * bahn + figur];
    }

    public void beiAenderung(Runnable aktion) { beiAenderung = aktion; }

    public boolean empfangen(String text) {
        if (!text.startsWith("ZUG|S|")) return false;
        SwingUtilities.invokeLater(() -> anzeigen(text));
        return true;
    }

    private void anzeigen(String text) {
        String[] daten = text.split("\\|", -1);
        if (daten.length != 10) return;
        try {
            long neu = Long.parseLong(daten[2]);
            if (neu < stand) return;
            int ich = Integer.parseInt(daten[3]);
            int dran = Integer.parseInt(daten[4]);
            int zuletzt = Integer.parseInt(daten[5]);
            int augen = Integer.parseInt(daten[6]);
            int versuch = Integer.parseInt(daten[7]);
            String aktionen = daten[8];
            String[] felder = daten[9].split(",", -1);
            if (felder.length != 16 || ich < 0 || ich > 3 || dran < -1 || dran > 3
                    || zuletzt < -1 || zuletzt > 3 || augen < 0 || augen > 6) return;
            int[] neuFelder = new int[16];
            for (int i = 0; i < 16; i++) {
                neuFelder[i] = Integer.parseInt(felder[i]);
                if (neuFelder[i] < -1 || neuFelder[i] > 71) return;
            }
            System.arraycopy(neuFelder, 0, positionen, 0, 16);
            stand = neu;
            eigeneBahn = ich;
            boolean w = dran == ich && aktionen.equals("W");
            wuerfel.setEnabled(w);
            for (int f = 0; f < 4; f++) {
                figuren[f].setEnabled(dran == ich && aktionen.contains(String.valueOf(f)));
                figuren[f].setText("Figur " + (f + 1) + " · " + feldname(getFeld(ich, f)));
            }
            if (dran == -1) hinweis.setText("Keine weiteren Züge freigegeben");
            else if (dran != ich) hinweis.setText("Bahn " + (dran + 1) + " ist am Zug");
            else if (!w) hinweis.setText("Wähle eine Figur");
            else if (versuch > 0) hinweis.setText("Noch einmal würfeln · Versuch " + (versuch + 1) + " von 3");
            else hinweis.setText(lokal ? "Bitte würfeln" : "Du bist am Zug");
            wurf.setText(zuletzt == -1 ? "Noch kein Wurf"
                    : "Letzter Wurf von " + (lokal ? "Spieler " + spielerNummer(zuletzt)
                    : "Bahn " + (zuletzt + 1)) + " · " + augen);
            beiAenderung.run();
        } catch (NumberFormatException ungueltig) {
            // Der letzte vollständig empfangene Stand bleibt erhalten.
        }
    }

    public static String feldname(int id) {
        if (id < 0) return "–";
        if (id < 40) return "Feld " + id;
        if (id < 56) return "Ziel " + (char) ('a' + (id - 40) % 4);
        return "Haus " + ((id - 56) % 4 + 1);
    }
}