package my_project.model;

import my_project.zug.ZugLogik;
import java.util.function.BiPredicate;

/** Eine gemeinsame Verarbeitung für lokale Züge und Nachrichten vom Client. */
public class ZugPartie {
    private ZugLogik logik;
    private final boolean[] belegt;
    private final int ersteBahn;
    private final int[] siege = new int[4];
    private final BiPredicate<Integer, ZugLogik> nachBewegung;
    private boolean gesperrt;
    private int letzteBahn = -1;

    // Jeder Spielstand erhält eine eindeutige Nummer, auch nach einem Neustart.
    private static long naechsteNummer = 0;
    private long stand = neueNummer();

    private int gewinner = -1;

    private static synchronized long neueNummer() {
        long nummer = naechsteNummer;
        naechsteNummer++;
        return nummer;
    }

    ZugPartie(boolean[] belegt, int ersteBahn, BiPredicate<Integer, ZugLogik> nachBewegung) {
        this.belegt = belegt.clone();
        this.ersteBahn = ersteBahn;
        logik = new ZugLogik(this.belegt, ersteBahn);
        this.nachBewegung = nachBewegung;
    }

    public static ZugPartie lokal(int anzahl) {
        if (anzahl < 2 || anzahl > 4) {
            throw new IllegalArgumentException("2 bis 4 Spieler nötig");
        }

        boolean[] belegt = new boolean[4];
        if (anzahl == 2) {
            belegt[0] = true;
            belegt[2] = true; // Gegenüberliegende Bahnen
        } else {
            for (int bahn = 0; bahn < anzahl; bahn++) {
                belegt[bahn] = true;
            }
        }
        return new ZugPartie(belegt, 0, (bahn, zustand) -> false);
    }

    int getAmZug() {
        return logik.getAmZug();
    }

    public String lokalAusfuehren(String befehl) {
        ausfuehren(getAmZug(), befehl);
        // Nach einem Zug kann bereits der nächste Spieler an der Reihe sein.
        return standFuer(getAmZug());
    }

    boolean ausfuehren(int bahn, String befehl) {

        if (befehl.equals("ZUG:RESET") && gesperrt) {
            logik = new ZugLogik(belegt, ersteBahn);
            gesperrt = false;
            gewinner = -1;
            letzteBahn = -1;
            stand = neueNummer();
            return true;
        }

        if (gesperrt) {
            return false;
        }
        // Nur Befehle mit der aktuellen Standnummer können etwas verändern.
        if (befehl.equals("ZUG:W:" + stand)) {
            if (!logik.wuerfeln(bahn)) {
                return false;
            }
            letzteBahn = bahn;
        } else if (befehl.startsWith("ZUG:F:")) {
            int figur = figurAusBefehl(befehl);
            if (figur == -1 || !logik.bewegen(bahn, figur)) {
                return false;
            }

            int position = logik.getFeld(bahn, figur);

            if (position >= 40 + bahn * 4
                    && position <= 43 + bahn * 4) {

                if (alleFigurenImZiel(bahn)) {
                    gesperrt = true;
                    gewinner = bahn;
                    siege[bahn]++;
                }
            }
            gesperrt = gesperrt || nachBewegung.test(bahn, logik);
        } else {
            return false;
        }

        stand = neueNummer();
        return true;
    }
    private boolean alleFigurenImZiel(int bahn) {

        for (int figur = 0; figur < 4; figur++) {

            int position = logik.getFeld(bahn, figur);

            if (position < 40 + bahn * 4 || position > 43 + bahn * 4) {
                return false;
            }
        }

        return true;
    }

    // Beispiel ZUG|F|12|2 wählt Figur 3 beim Stand 12.
    private int figurAusBefehl(String befehl) {
        for (int figur = 0; figur < 4; figur++) {
            if (befehl.equals("ZUG:F:" + stand + ":" + figur)) {
                return figur;
            }
        }
        return -1;
    }

    void sperren() {
        gesperrt = true;
        stand = neueNummer();
    }

    public int[] getSiege() {
        return siege.clone();
    }

    private String siegeAlsText() {
        return siege[0] + "," + siege[1] + ","
                + siege[2] + "," + siege[3];
    }

    String standFuer(int bahn) {
        int dran = getAmZug();
        if (gesperrt) {
            dran = -1;
        }
        // ZugPanel liest die Werte in genau dieser Reihenfolge.
        return "ZUG:S:" + stand + ":" + bahn + ":" + dran + ":" + letzteBahn
                + ":" + logik.getLetzterWurf() + ":" + logik.getVersuch()
                + ":" + erlaubteAktionen(bahn) + ":" + positionen() + ":" + gewinner
                + ":" + siegeAlsText();
    }

    private String erlaubteAktionen(int bahn) {
        if (gesperrt) {
            return "";
        }
        if (logik.darfWuerfeln(bahn)) {
            return "W";
        }
        String auswahl = "";
        for (int figur = 0; figur < 4; figur++) {
            if (logik.darfZiehen(bahn, figur)) {
                auswahl += figur;
            }
        }
        return auswahl;
    }

    private String positionen() {
        String text = "";
        for (int bahn = 0; bahn < 4; bahn++) {
            for (int figur = 0; figur < 4; figur++) {
                if (!text.isEmpty()) {
                    text += ",";
                }
                if (logik.istBesetzt(bahn)) {
                    text += logik.getFeld(bahn, figur);
                } else {
                    text += "-1";
                }
            }
        }
        return text;
    }
}