package my_project.view;

import javax.swing.*;
import java.awt.GridLayout;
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
    private Runnable beiAenderung = () -> {};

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
        add(wurf);
        add(wuerfel);
        wuerfel.addActionListener(e -> anfragen("ZUG|W|" + stand));
        for (int figur = 0; figur < 4; figur++) {
            figuren[figur] = figurButton(figur);
            add(figuren[figur]);
        }
        sperren();
    }

    private JButton figurButton(int nummer) {
        JButton button = new JButton("Figur " + (nummer + 1));
        button.addActionListener(e -> anfragen("ZUG|F|" + stand + "|" + nummer));
        return button;
    }

    public int getEigeneBahn() { return eigeneBahn; }
    public long getStand() { return stand; }

    public void standAnfordern() { senden.accept("ZUG|STATUS"); }

    private void sperren() {
        wuerfel.setEnabled(false);
        for (JButton figur : figuren) {
            figur.setEnabled(false);
        }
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
        if (bahn < 0 || bahn > 3 || figur < 0 || figur > 3) {
            return -1;
        }
        return positionen[4 * bahn + figur];
    }

    public void beiAenderung(Runnable aktion) { beiAenderung = aktion; }

    public boolean empfangen(String text) {
        if (!text.startsWith("ZUG|S|")) {
            return false;
        }
        // Swing darf die Buttons nur auf dem Oberflächen-Thread verändern.
        SwingUtilities.invokeLater(() -> anzeigen(text));
        return true;
    }

    // Die Reihenfolge steht in ZugPartie.standFuer().
    private void anzeigen(String text) {
        String[] daten = text.split("[|]", -1);
        if (daten.length != 10) {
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
            eigeneBahn = bahn;
            buttonsAktualisieren(dran, aktionen);
            hinweisAnzeigen(dran, versuch);
            wurfAnzeigen(zuletzt, augen);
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

    private void hinweisAnzeigen(int dran, int versuch) {
        if (dran == -1) {
            hinweis.setText("Keine weiteren Züge freigegeben");
        } else if (dran != eigeneBahn) {
            hinweis.setText("Bahn " + (dran + 1) + " ist am Zug");
        } else if (!wuerfel.isEnabled()) {
            hinweis.setText("Wähle eine Figur");
        } else if (versuch > 0) {
            hinweis.setText("Noch einmal würfeln · Versuch " + (versuch + 1) + " von 3");
        } else if (lokal) {
            hinweis.setText("Bitte würfeln");
        } else {
            hinweis.setText("Du bist am Zug");
        }
    }

    private void wurfAnzeigen(int zuletzt, int augen) {
        if (zuletzt == -1) {
            wurf.setText("Noch kein Wurf");
            return;
        }
        String name = "Bahn " + (zuletzt + 1);
        if (lokal) {
            name = "Spieler " + spielerNummer(zuletzt);
        }
        wurf.setText("Letzter Wurf von " + name + " · " + augen);
    }

    public static String feldname(int id) {
        if (id < 0) return "–";
        if (id < 40) return "Feld " + id;
        if (id < 56) return "Ziel " + (char) ('a' + (id - 40) % 4);
        return "Haus " + ((id - 56) % 4 + 1);
    }
}