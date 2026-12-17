package my_project.model;

import my_project.zug.ZugLogik;
import java.util.function.BiPredicate;

/**
 * Verarbeitet die Befehle einer Partie für das lokale Spiel und für den Server. {@link ZugLogik}
 * entscheidet, ob ein Zug erlaubt ist. Diese Klasse vergibt Standnummern, erkennt den Sieg und
 * zählt gewonnene Runden.
 *
 * <p>Eine Standnummer gehört zu einem bestimmten Spielzustand. Ändert ein gültiger Befehl diesen
 * Zustand, bekommt er eine neue Nummer. Eine zweite, verspätete Kopie des alten Würfel- oder
 * Zugbefehls kann dadurch keine weitere Aktion auslösen.</p>
 */
public class ZugPartie {
    private ZugLogik logik;
    private final boolean[] belegt;
    private final int ersteBahn;
    private final int[] siege = new int[4];
    private final BiPredicate<Integer, ZugLogik> nachBewegung;
    private boolean gesperrt;
    private int letzteBahn = -1;

    // Die Standnummern laufen über mehrere Runden derselben Anwendung hinweg weiter.
    private static long naechsteNummer = 0;
    private long stand = neueNummer();

    private int gewinner = -1;

    /**
     * Vergibt über alle Partien derselben laufenden Anwendung hinweg fortlaufende Nummern. Auch
     * wenn mehrere Threads gleichzeitig eine Nummer anfordern, erhält jeder eine andere.
     *
     * @return nächste Standnummer, beginnend bei 0
     */
    private static synchronized long neueNummer() {
        long nummer = naechsteNummer;
        naechsteNummer++;
        return nummer;
    }

    /**
     * Kopiert die Bahnbelegung und initialisiert alle Figuren über die Zuglogik. Eine zusätzliche
     * Prüffunktion kann die Partie nach einer Bewegung sperren, sofern der Zug noch keinen Sieg
     * ausgelöst hat.
     *
     * @param belegt vier Einträge, jeweils {@code true} für eine mitspielende Bahn
     * @param ersteBahn Bahnindex des ersten Spielers
     * @param nachBewegung Funktion mit ziehender Bahn und aktuellem Zustand, die bei {@code true}
     *     die Runde sperrt
     * @throws IllegalArgumentException bei falscher Anzahl von Bahnen oder ungültiger bzw. freier
     *     Startbahn
     */
    ZugPartie(boolean[] belegt, int ersteBahn, BiPredicate<Integer, ZugLogik> nachBewegung) {
        this.belegt = belegt.clone();
        this.ersteBahn = ersteBahn;
        logik = new ZugLogik(this.belegt, ersteBahn);
        this.nachBewegung = nachBewegung;
    }

    /**
     * Erstellt eine Partie an einem Rechner. Bei zwei Spielern liegen die belegten Bahnen 0 und 2
     * einander gegenüber. Bei drei oder vier Spielern sind die Bahnen ab 0 fortlaufend belegt.
     *
     * @param anzahl Anzahl der lokalen Spieler
     * @return neue Partie mit Bahn 0 als erster aktiver Bahn
     * @throws IllegalArgumentException bei weniger als zwei oder mehr als vier Spielern
     */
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

    /**
     * Fragt die aktive Bahn der Zuglogik ab. Die gesonderte Sperre der Partie wird erst beim
     * Erstellen der Nachricht berücksichtigt.
     *
     * @return Bahnindex der Zuglogik von 0 bis 3
     */
    int getAmZug() {
        return logik.getAmZug();
    }

    /**
     * Führt den Befehl für die gerade aktive Bahn aus. Da das Fenster nach dem Zug bereits dem
     * nächsten Spieler gehören kann, wird die aktive Bahn für die Antwort erneut abgefragt.
     *
     * @param befehl Statusanfrage, Würfelbefehl, Figurenauswahl oder Neustart
     * @return Spielstand für die nach der Verarbeitung aktive Bahn, auch bei einer abgelehnten
     *     Aktion
     */
    public String lokalAusfuehren(String befehl) {
        ausfuehren(getAmZug(), befehl);
        // Nach einem Zug kann bereits der nächste Spieler an der Reihe sein.
        return standFuer(getAmZug());
    }

    /**
     * Prüft einen Befehl und ändert bei Erfolg die Partie. Würfeln und Figurenauswahl müssen zur
     * aktuellen Standnummer passen. Nach einer Bewegung prüft die Partie, ob alle vier Figuren der
     * ziehenden Bahn im Ziel stehen. In diesem Fall zählt sie einen Sieg und sperrt weitere Züge.
     *
     * <p>{@code ZUG:RESET} startet nur aus einer gesperrten Partie eine neue Runde. Die Figuren
     * kehren ins Haus zurück, die bisher erzielten Siege bleiben erhalten. Eine reine
     * Statusanfrage verändert den Stand nicht.</p>
     *
     * @param bahn Bahn des Absenders von 0 bis 3
     * @param befehl vollständige Nachricht, etwa {@code ZUG:W:12} für einen Wurf bei Stand 12
     * @return {@code true}, wenn der Befehl einen neuen Spielstand erzeugt hat
     */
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

    /**
     * Prüft jede der vier Figuren gegen die vier Zielfelder ihrer eigenen Bahn. Für Bahn 1 sind
     * das zum Beispiel die Feldnummern 44 bis 47.
     *
     * @param bahn Index der zu prüfenden Bahn
     * @return {@code true}, wenn alle vier Positionen in der eigenen Zielreihe liegen
     */
    private boolean alleFigurenImZiel(int bahn) {

        for (int figur = 0; figur < 4; figur++) {

            int position = logik.getFeld(bahn, figur);

            if (position < 40 + bahn * 4 || position > 43 + bahn * 4) {
                return false;
            }
        }

        return true;
    }

    /**
     * Vergleicht den gesamten Befehl mit den vier möglichen Figurenauswahlen des aktuellen Stands.
     * Bei Stand 12 wählt {@code ZUG:F:12:2} die dritte Figur.
     *
     * @param befehl empfangener Auswahlbefehl
     * @return Figurenindex von 0 bis 3 oder {@code -1} bei falschem Format, falschem Index oder
     *     veraltetem Stand
     */
    private int figurAusBefehl(String befehl) {
        for (int figur = 0; figur < 4; figur++) {
            if (befehl.equals("ZUG:F:" + stand + ":" + figur)) {
                return figur;
            }
        }
        return -1;
    }

    /**
     * Unterbindet weitere Züge und vergibt für die Sperre eine neue Standnummer. Dadurch lässt
     * sich auch ein Verbindungsabbruch ohne Gewinner darstellen.
     */
    void sperren() {
        gesperrt = true;
        stand = neueNummer();
    }

    /**
     * Gibt den bisherigen Rundenerfolg jeder Bahn weiter, ohne das interne Array freizugeben.
     *
     * @return Kopie der vier Siegzähler in Bahnreihenfolge
     */
    public int[] getSiege() {
        return siege.clone();
    }

    /**
     * Bereitet die Siegzähler für das letzte Feld der Standnachricht auf.
     *
     * @return vier durch Kommas getrennte Zahlen für die Bahnen 0 bis 3
     */
    private String siegeAlsText() {
        return siege[0] + "," + siege[1] + ","
                + siege[2] + "," + siege[3];
    }

    /**
     * Erstellt eine Nachricht für genau eine Empfängerbahn. Die Positionen sind für alle gleich,
     * die erlaubten Aktionen hängen vom Empfänger ab. {@link my_project.view.ZugPanel} liest die
     * zwölf durch Doppelpunkte getrennten Teile in folgender Reihenfolge.
     *
     * <p>{@code ZUG:S:Stand:Empfänger:AmZug:LetzterWerfer:Augen:Versuch:Aktionen:Positionen:Gewinner:Siege}</p>
     *
     * <p>Bei einer Sperre ist {@code AmZug} gleich {@code -1}. Auch ein noch unbekannter Werfer
     * und ein fehlender Gewinner werden mit {@code -1} dargestellt. Das Aktionsfeld darf leer
     * sein.</p>
     *
     * @param bahn Index der Empfängerbahn von 0 bis 3
     * @return vollständige Standnachricht einschließlich der 16 Figurenpositionen und vier
     *     Siegzähler
     */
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

    /**
     * Übersetzt die Möglichkeiten einer Bahn in das Aktionsfeld der Standnachricht. Beispielsweise
     * bedeutet {@code 02}, dass die erste und die dritte Figur gewählt werden dürfen.
     *
     * @param bahn Bahn des Empfängers
     * @return {@code W} zum Würfeln, die erlaubten Figurenindizes ohne Trennzeichen oder ein
     *     leerer Text
     */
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

    /**
     * Schreibt die Figurenpositionen erst nach Bahn, dann nach Figur geordnet in eine Liste. Eine
     * freie Bahn belegt vier Einträge mit dem Wert {@code -1}, damit sich die Indizes der übrigen
     * Figuren nicht verschieben.
     *
     * @return 16 durch Kommas getrennte Feldnummern oder Platzhalter
     */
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