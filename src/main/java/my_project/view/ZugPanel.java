package my_project.view;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Zeigt den letzten Wurf an und gibt die erlaubten Aktionen für die eigene Bahn frei. Die
 * Brettansicht nutzt dieselben Freigaben für die Aura und die Auswahl per Mausklick. Beide
 * Eingabewege schicken deshalb denselben Befehl.
 *
 * <p>Im lokalen Spiel liefert {@link my_project.model.ZugPartie#lokalAusfuehren(String)} die
 * Antwort sofort. Im Netzwerk trifft der Stand später über {@link #empfangen(String)} ein. In
 * beiden Fällen wertet {@link #anzeigen(String)} dieselbe Nachricht aus.</p>
 */
public class ZugPanel extends JPanel {
    private Consumer<String> senden;
    private boolean lokal;
    private JButton[] figuren;
    /**
     * Je vier Feldnummern pro Bahn, geordnet nach {@code 4 * bahn + figur}. Der Wert {@code -1}
     * steht für eine freie Bahn oder einen noch fehlenden Stand.
     */
    private int[] positionen = new int[16];
    private long stand = -1;
    private int eigeneBahn = -1;
    private int augenzahl;
    private Runnable beiAenderung = () -> {};
    private int gewinner = -1;
    private int[] siege = new int[4];
    private JPanel panel1;
    private JButton wuerfelButton;
    private JButton figur1Button;
    private JButton figur2Button;
    private JButton figur3Button;
    private JButton figur4Button;
    private JLabel hinweisLabel;
    private JLabel wurfLabel;

    /**
     * Erstellt das Bedienfeld für eine Netzwerkpartie. Die Zugknöpfe bleiben bis zum ersten
     * empfangenen Spielstand gesperrt.
     *
     * @param senden Funktion, die den Befehl über die Clientverbindung versendet
     */
    public ZugPanel(Consumer<String> senden) {
        this.senden = senden;
        lokal = false;
        aufbauen();
    }

    /**
     * Erstellt das lokale Bedienfeld. Die übergebene Funktion führt den Befehl direkt aus und
     * liefert den neuen Stand noch auf dem Swing-Ereignisthread zurück.
     *
     * @param ausfuehren Funktion, die zu einem Spielbefehl die Antwort der lokalen Partie liefert
     */
    private ZugPanel(Function<String, String> ausfuehren) {
        senden = befehl -> {
            String antwort = ausfuehren.apply(befehl);
            anzeigen(antwort);
        };
        lokal = true;
        aufbauen();
    }

    /**
     * Verknüpft die Bedienelemente mit einer lokalen Partie. Das gemeinsame Fenster wechselt nach
     * dem Zug auf die jeweils aktive Bahn.
     *
     * @param ausfuehren lokale Verarbeitung eines Befehls mit direkter Rückgabe des Spielstands
     * @return eingerichtetes Panel für das Spiel an einem Rechner
     */
    public static ZugPanel lokal(Function<String, String> ausfuehren) {
        return new ZugPanel(ausfuehren);
    }

    /**
     * Gibt an, wie das Zugpanel seine Antworten erhält.
     *
     * @return {@code true}, wenn alle Spieler dieselbe lokale Oberfläche nutzen
     */
    public boolean istLokal() { return lokal; }

    /**
     * Zählt die belegten Bahnen bis einschließlich der angegebenen Bahn. So wird bei zwei Spielern
     * die interne Bahn 2 in der lokalen Anzeige zu Spieler 2, weil Bahn 1 frei bleibt.
     *
     * @param bahn Index einer belegten Bahn von 0 bis 3
     * @return fortlaufende Spielernummer ab 1
     */
    int spielerNummer(int bahn) {
        int nummer = 0;
        for (int b = 0; b <= bahn; b++) {
            if (getFeld(b, 0) != -1) nummer++;
        }
        return nummer;
    }

    /**
     * Kennzeichnet zunächst alle Positionen als unbekannt und verbindet die Knöpfe mit den
     * Spielbefehlen. Jeder Figurenknopf speichert seinen eigenen Index. Die Standnummer wird erst
     * beim Klick gelesen, damit der Befehl zum angezeigten Stand passt.
     */
    private void aufbauen() {
        // -1 bedeutet, dass noch keine Position bekannt ist.
        for (int i = 0; i < positionen.length; i++) {
            positionen[i] = -1;
        }
        if (panel1 == null) {
            formOhneCompiler();
        }
        setLayout(new BorderLayout());
        add(panel1, BorderLayout.CENTER);
        wurfLabel.setIconTextGap(12);
        wuerfelButton.addActionListener(e -> anfragen("ZUG:W:" + stand));
        figuren = new JButton[]{
                figur1Button, figur2Button, figur3Button, figur4Button
        };
        for (int i = 0; i < figuren.length; i++) {
            final int figurNummer = i;
            figuren[i].addActionListener(
                    e -> anfragen("ZUG:F:" + stand + ":" + figurNummer)
            );
        }
        sperren();
    }

    /**
     * Erstellt die beiden Anzeigen sowie die Knöpfe für den Würfel und die vier Figuren, falls das
     * IntelliJ-Formular nicht eingebunden wurde.
     */
    private void formOhneCompiler() {
        panel1 = new JPanel(new GridLayout(7, 1, 0, 5));
        hinweisLabel = new JLabel("Warte auf den Zugstand …");
        wurfLabel = new JLabel("Noch kein Wurf");
        wuerfelButton = new JButton("Würfeln");
        figur1Button = new JButton("Figur 1");
        figur2Button = new JButton("Figur 2");
        figur3Button = new JButton("Figur 3");
        figur4Button = new JButton("Figur 4");
        panel1.add(hinweisLabel);
        panel1.add(wurfLabel);
        panel1.add(wuerfelButton);
        panel1.add(figur1Button);
        panel1.add(figur2Button);
        panel1.add(figur3Button);
        panel1.add(figur4Button);
    }

    /**
     * Liest das Ergebnis der aktuellen Runde aus dem letzten übernommenen Stand.
     *
     * @return Index der Siegerbahn oder {@code -1}, solange kein Gewinner feststeht
     */
    public int getGewinner() { return gewinner; }

    /**
     * Stellt die Zahl der gewonnenen Runden je Bahn für die Anzeige bereit.
     *
     * @return Kopie der vier Siegzähler in Bahnreihenfolge
     */
    public int[] getSiege() {
        return siege.clone();
    }

    /**
     * Sendet nach einem festgestellten Sieg den Befehl {@code ZUG:RESET}. Die Partie setzt den
     * Spielstand zurück und behält die bisherigen Siege.
     */
    public void neueRundeAnfordern() {
        if (gewinner != -1) {
            senden.accept("ZUG:RESET");
        }
    }

    /**
     * Gibt an, für wen die Bedienelemente gelten. Im Netzwerk bleibt die zugewiesene Bahn fest.
     * Lokal folgt sie dem Spieler am Zug und nach Rundenende dem Gewinner.
     *
     * @return Bahnindex von 0 bis 3 oder {@code -1} vor dem ersten Stand
     */
    public int getEigeneBahn() { return eigeneBahn; }

    /**
     * Liefert die Nummer, die den angezeigten Zustand einem Würfel- oder Auswahlbefehl zuordnet.
     *
     * @return zuletzt übernommene Standnummer oder {@code -1} vor der ersten Antwort
     */
    public long getStand() { return stand; }

    /**
     * Fordert mit {@code ZUG:STATUS} die aktuellen Positionen und erlaubten Aktionen an, ohne
     * einen Zug auszuführen.
     */
    public void standAnfordern() { senden.accept("ZUG:STATUS"); }

    /**
     * Deaktiviert den Würfel und alle Figurenknöpfe, bis der nächste Stand eine Aktion erlaubt.
     */
    private void sperren() {
        wuerfelButton.setEnabled(false);
        for (JButton figur : figuren) {
            figur.setEnabled(false);
        }
    }

    /**
     * Sperrt vor dem Absenden alle Zugknöpfe und benachrichtigt die Ansicht. Dadurch verschwinden
     * Aura und Vorschau sofort, und ein zweiter Klick kann denselben Zug nicht erneut anfordern.
     *
     * @param befehl Würfel- oder Figurenbefehl mit der aktuellen Standnummer
     */
    private void anfragen(String befehl) {
        sperren();
        beiAenderung.run(); // Aura und Vorschau sofort entfernen.
        senden.accept(befehl);
    }

    /**
     * Verarbeitet einen Klick auf dem Brett über denselben Knopf wie die Figurenauswahl im
     * Bedienfeld. Diese Methode wird auf dem Swing-Ereignisthread aufgerufen.
     *
     * @param bahn Bahn der angeklickten Figur
     * @param figur Figurenindex von 0 bis 3
     * @return {@code true}, wenn der passende Knopf betätigt wurde. Die endgültige Zugprüfung
     *     erfolgt in der Partie.
     */
    public boolean figurWaehlen(int bahn, int figur) {
        if (bahn != eigeneBahn || figur < 0 || figur >= 4 || !figuren[figur].isEnabled()) {
            return false;
        }
        figuren[figur].doClick(0);
        return true;
    }

    /**
     * Liefert den letzten Wurf, den die Brettansicht für die Wegvorschau nutzt.
     *
     * @return Augenzahl von 1 bis 6 oder 0 vor dem ersten Wurf
     */
    public int getAugenzahl() { return augenzahl; }

    /**
     * Prüft die Freigabe des zugehörigen Figurenknopfs. So stimmen die leuchtenden Figuren auf dem
     * Brett mit den im Bedienfeld möglichen Aktionen überein.
     *
     * @param bahn Bahn der Figur
     * @param figur Index der Figur
     * @return {@code true}, wenn die eigene Figur momentan ausgewählt werden kann
     */
    public boolean istFigurBewegbar(int bahn, int figur) {
        return bahn == eigeneBahn && figur >= 0 && figur < 4
                && figuren[figur].isEnabled();
    }

    /**
     * Ordnet jeder Bahn vier aufeinanderfolgende Einträge im Positionsarray zu. Für Bahnindex 2
     * und Figurenindex 1 ergibt sich zum Beispiel der Arrayindex {@code 4 * 2 + 1 = 9}.
     *
     * @param bahn Index der Bahn
     * @param figur Index der Figur
     * @return Feldnummer von 0 bis 71 oder {@code -1} für ungültige Indizes, freie Bahnen oder
     *     noch unbekannte Positionen
     */
    public int getFeld(int bahn, int figur) {
        if (bahn < 0 || bahn > 3 || figur < 0 || figur > 3) {
            return -1;
        }
        return positionen[4 * bahn + figur];
    }

    /**
     * Registriert eine Aktion, die nach dem Sperren der Bedienelemente oder nach der Übernahme
     * eines Spielstands die umgebende Ansicht aktualisiert.
     *
     * @param aktion beim Aktualisieren des Panels auszuführende Funktion
     */
    public void beiAenderung(Runnable aktion) { beiAenderung = aktion; }

    /**
     * Erkennt Standnachrichten am Anfang {@code ZUG:S:} und plant ihre Verarbeitung auf dem
     * Swing-Ereignisthread ein. Das Netzwerk kann so Daten empfangen, während Swing die Oberfläche
     * aktualisiert.
     *
     * @param text vom Server empfangene Zeile
     * @return {@code true}, wenn eine Standnachricht zur Prüfung eingeplant wurde, auch wenn sich
     *     ihr Inhalt später als ungültig erweist
     */
    public boolean empfangen(String text) {
        if (!text.startsWith("ZUG:S:")) {
            return false;
        }
        // Swing darf die Buttons nur auf dem Oberflächen-Thread verändern.
        SwingUtilities.invokeLater(() -> anzeigen(text));
        return true;
    }

    /**
     * Zerlegt die Standnachricht in zwölf Teile. Der zweite Parameter {@code -1} von {@code split}
     * erhält auch leere Einträge am Ende. Die Methode prüft unter anderem die Standnummer, die
     * Bahnen, die vier Siegzähler und die 16 Positionen. Ältere Stände werden verworfen.
     *
     * <p>Nach Übernahme der Werte werden Knöpfe, Zughinweis und Würfelanzeige gemeinsam
     * aktualisiert. Lokal bleibt bei einem Sieg die Gewinnerbahn sichtbar, selbst wenn die
     * Zuglogik schon zur nächsten Bahn gewechselt hat.</p>
     */
    private void anzeigen(String text) {
        String[] daten = text.split("[:]", -1);
        if (daten.length != 12) {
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
            String[] siegeDaten = daten[11].split(",");

            if (siegeDaten.length != 4) return;

            int[] neueSiege = new int[4];

            for (int i = 0; i < 4; i++) {
                neueSiege[i] = Integer.parseInt(siegeDaten[i]);

                if (neueSiege[i] < 0) return;
            }

            if (neuerGewinner < -1 || neuerGewinner > 3) return;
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
            siege = neueSiege;
            eigeneBahn = bahn;
            // Die Zuglogik kann beim letzten Zug schon zum nächsten Spieler wechseln.
            if (lokal && gewinner != -1) {
                eigeneBahn = gewinner;
            }
            augenzahl = augen;
            buttonsAktualisieren(dran, aktionen);
            hinweisAnzeigen(dran, versuch, augen);
            wurfAnzeigen(zuletzt, augen, dran == zuletzt && versuch > 0);
            beiAenderung.run();
        } catch (NumberFormatException fehler) {
            // Bei einer fehlerhaften Nachricht bleibt der bisherige Stand erhalten.
        }
    }

    /**
     * Prüft alle 16 Positionen in einem vorläufigen Array. Erst wenn jede Zahl im Bereich von
     * {@code -1} bis 71 liegt, ersetzt das Array die bisher angezeigten Positionen.
     *
     * @param text durch Kommas getrennte Positionen in Bahn- und Figurenreihenfolge
     * @return {@code true} nach vollständiger Übernahme, {@code false} bei falscher Anzahl oder
     *     einem Wert außerhalb des Bereichs
     * @throws NumberFormatException wenn ein Eintrag keine ganze Zahl ist. Die aufrufende Methode
     *     verwirft dann die Nachricht.
     */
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

    /**
     * Gibt nur für die aktive eigene Bahn die im Spielstand genannten Aktionen frei. Zusätzlich
     * erhält jeder Figurenknopf die aktuelle Feldbezeichnung.
     *
     * @param dran aktive Bahn oder {@code -1} bei einer gesperrten Partie
     * @param aktionen {@code W} zum Würfeln, erlaubte Figurenindizes wie {@code 02} oder ein
     *     leerer Text
     */
    private void buttonsAktualisieren(int dran, String aktionen) {
        boolean meinZug = gewinner == -1 && dran == eigeneBahn;
        wuerfelButton.setEnabled(meinZug && aktionen.equals("W"));
        for (int figur = 0; figur < 4; figur++) {
            boolean erlaubt = aktionen.contains(String.valueOf(figur));
            figuren[figur].setEnabled(meinZug && erlaubt);
            String ort = feldname(getFeld(eigeneBahn, figur));
            figuren[figur].setText("Figur " + (figur + 1) + " · " + ort);
        }
    }

    /**
     * Wählt aus dem Spielstand die nächste Handlungsaufforderung aus. Ein Spielende oder eine
     * Sperre hat Vorrang vor den Hinweisen zum Würfeln und zur Figurenauswahl.
     *
     * @param dran aktive Bahn oder {@code -1} bei einer Sperre
     * @param versuch Anzahl der bereits verbrauchten Würfelversuche
     * @param augen zuletzt gewürfelte Augenzahl
     */
    private void hinweisAnzeigen(int dran, int versuch, int augen) {
        if (gewinner != -1) {
            hinweisLabel.setText("Alle vier Figuren sind im Ziel.");
        } else if (dran == -1) {
            hinweisLabel.setText("Keine weiteren Züge freigegeben");
        } else if (dran != eigeneBahn) {
            hinweisLabel.setText("Bahn " + (dran + 1) + " ist am Zug");
        } else if (!wuerfelButton.isEnabled()) {
            hinweisLabel.setText("Wähle eine Figur");
        } else if (versuch > 0) {
            hinweisLabel.setText("Noch einmal würfeln · Versuch " + (versuch + 1) + " von 3");
        } else if (augen == 6) {
            hinweisLabel.setText("Du darfst noch einmal würfeln.");
        } else if (lokal) {
            hinweisLabel.setText("Bitte würfeln");
        } else {
            hinweisLabel.setText("Du bist am Zug");
        }
    }

    /**
     * Zeigt den Werfer, die Augenzahl und das passende Würfelbild an. Ein aktueller Wurf ist
     * hervorgehoben. Der abgeschlossene Wurf bleibt als Rückblick sichtbar, bis erneut gewürfelt
     * wird.
     *
     * @param zuletzt Bahn des letzten Werfers oder {@code -1} vor dem ersten Wurf
     * @param augen letzte Augenzahl oder 0 vor dem ersten Wurf
     * @param aktuell ob der Wurf zur laufenden Würfel- oder Auswahlphase gehört
     */
    private void wurfAnzeigen(int zuletzt, int augen, boolean aktuell) {
        if (zuletzt == -1 || augen == 0) {
            wurfLabel.setIcon(null);
            wurfLabel.setText("Noch kein Wurf");
            return;
        }

        String name = "Bahn " + (zuletzt + 1);
        if (lokal) {
            name = "Spieler " + spielerNummer(zuletzt);
        }

        if (aktuell) {
            wurfLabel.setForeground(new Color(18, 68, 130));
            wurfLabel.setFont(hinweisLabel.getFont().deriveFont(Font.BOLD, 18f));
            wurfLabel.setText(name + " hat eine " + augen + " gewürfelt");
        } else {
            wurfLabel.setForeground(new Color(82, 91, 104));
            wurfLabel.setFont(hinweisLabel.getFont().deriveFont(Font.PLAIN, 15f));
            wurfLabel.setText("Letzter Wurf von " + name + " · " + augen);
        }
        wurfLabel.setIcon(wuerfelBild(augen, wurfLabel.getForeground()));
    }

    /**
     * Zeichnet die Würfelpunkte auf ein Bild mit abgerundeten Ecken. Ungerade Zahlen erhalten
     * einen Mittelpunkt. Ab zwei und ab vier Augen kommt je ein diagonales Paar hinzu. Bei sechs
     * ergänzen zwei seitliche Punkte das Bild.
     *
     * @param augen darzustellende Augenzahl von 1 bis 6
     * @param farbe Hintergrundfarbe des Würfels
     * @return fertiges Symbol mit 44 × 44 Pixeln für die Wurfanzeige
     */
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

    /**
     * Übersetzt eine interne Feldnummer in eine lesbare Bezeichnung. Auf dem Rundweg bleibt die
     * Nummer erhalten. Bei den Ziel- und Hausfeldern liefert der Rest bei Division durch vier die
     * Position innerhalb der jeweiligen Bahn.
     *
     * @param id Feldnummer von 0 bis 71 oder ein negativer Wert für eine unbekannte Position
     * @return Feldnummer mit Bezeichnung, Ziel a bis d, Haus 1 bis 4 oder ein Strich bei fehlender
     *     Position
     */
    public static String feldname(int id) {
        if (id < 0) return "–";
        if (id < 40) return "Feld " + id;
        if (id < 56) return "Ziel " + (char) ('a' + (id - 40) % 4);
        return "Haus " + ((id - 56) % 4 + 1);
    }
}