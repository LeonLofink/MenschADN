package my_project.control;

import my_project.model.Client1;
import my_project.model.ZugPartie;
import my_project.view.VerbindungsFenster;
import my_project.view.ZugPanel;
import my_project.view.FarbAuswahl;
import my_project.view.NetzAnsicht;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

/**
 * Steuert den Wechsel zwischen Verbindung, Farbauswahl, Warteraum und Spielbrett. Lokal wählen
 * alle Spieler nacheinander an einem Rechner. Im Netzwerk bestätigt der Server jede Farbe und
 * sendet anschließend die Bahnbelegung und den Zugstand.
 *
 * <p>Die Oberfläche erhält in beiden Spielmodi ein {@link ZugPanel}. Nur der Weg eines Befehls
 * unterscheidet sich. Lokal antwortet {@link ZugPartie} direkt, im Netzwerk liefert
 * {@link Client1} die Antwort später.</p>
 */
public class UIController {
    private final VerbindungsFenster verbindungsseite = new VerbindungsFenster();
    private final String hostAdressen;
    private final int port;
    private JFrame fenster;
    private volatile Client1 client;
    private boolean verbindet;
    private Timer pruefung;
    private JLabel wartestand;
    private FarbAuswahl farbAuswahl;
    /** Während die Bestätigung aussteht, wird keine zweite Farbanfrage gesendet. */
    private boolean farbeGesendet;
    /** Zeigt an, ob der Server die eigene Farbe verbindlich angenommen hat. */
    private boolean farbeBestaetigt;
    /** Merkt, ob seit dem Verbindungsaufbau eine Netzmeldung eingetroffen ist. */
    private boolean serverAntwort;
    /** Gibt an, ob die Farbliste der vier Bahnen bereits in die Brettansicht übernommen wurde. */
    private boolean farbenEmpfangen;

    /** Bereitet den Beitritt zu einem fremden Server mit dem Standardport 6666 vor. */
    public UIController() { this(null, 6666); }

    /**
     * Richtet den Verbindungsdialog ein. Beim Host führt die eigene Verbindung über
     * {@code 127.0.0.1}. Im Warteraum sieht er die LAN-Adressen, die er den Mitspielern mitteilen
     * kann.
     *
     * @param hostAdressen anzuzeigende Adressen des Hosts oder {@code null} beim Beitritt
     * @param port Serverport für den eigenen Client des Hosts
     */
    public UIController(String hostAdressen, int port) {
        this.hostAdressen = hostAdressen;
        this.port = port;
        verbindungsseite.setVerbindungsAktion(this::verbinden);
        if (hostAdressen != null) verbindungsseite.vorbelegen("127.0.0.1", port);
    }

    /**
     * Öffnet ein gemeinsames Fenster und beginnt mit der Farbe des ersten Spielers.
     *
     * @param anzahl Anzahl der Mitspieler am Gerät, 2 bis 4
     */
    public static void lokalStarten(int anzahl) {
        JFrame fenster = new JFrame("Farbauswahl · Lokales Spiel");
        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        lokalFarbeWaehlen(fenster, anzahl, 0, new Color[4]);
        fenster.setVisible(true);
    }

    /**
     * Fragt pro Aufruf genau eine Farbe ab. Erst die Bestätigung einer noch freien Farbe löst den
     * Aufruf für den nächsten Spieler aus. Bei zwei Spielern werden die gegenüberliegenden Bahnen
     * 0 und 2 belegt. Nach der letzten Auswahl entsteht die lokale Partie.
     *
     * @param fenster gemeinsam genutztes Fenster
     * @param anzahl Anzahl der Spieler
     * @param nummer Index des nächsten Spielers ab 0, bei {@code anzahl} ist die Auswahl
     *     vollständig
     * @param farben bisherige Auswahl nach Bahn, freie Einträge sind {@code null}
     */
    private static void lokalFarbeWaehlen(JFrame fenster, int anzahl, int nummer, Color[] farben) {
        if (nummer == anzahl) {
            ZugPartie partie = ZugPartie.lokal(anzahl);
            ZugPanel panel = ZugPanel.lokal(partie::lokalAusfuehren);
            NetzAnsicht spiel = new NetzAnsicht(panel);
            for (int b = 0; b < 4; b++) {
                if (farben[b] != null) spiel.setSpielerfarbe(b, farben[b]);
            }
            panel.beiAenderung(spiel::aktualisieren);
            panel.standAnfordern();
            fenster.setTitle("Lokales Spiel · " + anzahl + " Spieler");
            spielAnzeigen(fenster, spiel);
            return;
        }
        // Bei zwei Spielern liegen die Bahnen 0 und 2 einander gegenüber.
        int bahn = anzahl == 2 ? nummer * 2 : nummer;
        FarbAuswahl auswahl = new FarbAuswahl();
        auswahl.setBestaetigungsAktion(farbe -> {
            for (Color vergeben : farben) {
                if (farbe.equals(vergeben)) {
                    auswahl.zeigeFehler("Diese Farbe ist bereits vergeben.");
                    return;
                }
            }
            farben[bahn] = farbe;
            lokalFarbeWaehlen(fenster, anzahl, nummer + 1, farben);
        });
        farbseiteAnzeigen(fenster, auswahl, "Spieler " + (nummer + 1) + " von " + anzahl, null);
    }

    /**
     * Setzt die Farbauswahl zusammen mit einer Überschrift in das vorhandene Fenster. Im Netzwerk
     * kann der Spieler zusätzlich die Verbindung trennen.
     *
     * @param fenster Fenster für die Farbauswahl
     * @param auswahl Formular mit Eingabefeldern und Figurenvorschau
     * @param titel Überschrift für den aktuellen Spieler
     * @param verlassen Aktion beim Trennen der Verbindung oder {@code null} für das lokale Spiel
     */
    private static void farbseiteAnzeigen(JFrame fenster, FarbAuswahl auswahl, String titel,
                                         Runnable verlassen) {
        JPanel seite = new JPanel(new BorderLayout(0, 8));
        seite.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        seite.add(new JLabel(titel, SwingConstants.CENTER), BorderLayout.NORTH);
        seite.add(auswahl.getPanel(), BorderLayout.CENTER);
        if (verlassen != null) {
            JButton abbrechen = new JButton("Verbindung trennen");
            abbrechen.addActionListener(e -> verlassen.run());
            seite.add(abbrechen, BorderLayout.SOUTH);
        }
        fenster.setTitle("Farbauswahl · " + titel);
        fenster.setContentPane(seite);
        fenster.pack();
        fenster.setLocationRelativeTo(null);
        fenster.revalidate();
        fenster.repaint();
    }

    /**
     * Ersetzt den bisherigen Fensterinhalt durch das Spielbrett und die Zugsteuerung. Die Größe
     * wird auf die verfügbare Bildschirmfläche begrenzt.
     *
     * @param fenster bereits angelegtes Spielfenster
     * @param spiel gemeinsame Ansicht für Brett, Zug und Punktestand
     */
    private static void spielAnzeigen(JFrame fenster, NetzAnsicht spiel) {
        fenster.setContentPane(spiel);
        Rectangle platz = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        fenster.setSize(Math.min(1100, platz.width), Math.min(720, platz.height));
        fenster.setLocationRelativeTo(null);
        fenster.revalidate();
        fenster.repaint();
    }

    /**
     * Öffnet das Verbindungsfenster einmalig und registriert das Schließen des Clients beim
     * Programmende. Der Host startet den Verbindungsversuch automatisch.
     */
    public void starten() {
        if (fenster != null) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Client1 aktiv = client;
            if (aktiv != null) aktiv.close();
        }, "Client-beenden"));
        fenster = new JFrame();
        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        verbindungsfenster();
        fenster.setVisible(true);
        if (hostAdressen != null) verbinden();
    }

    /**
     * Zeigt wieder das Formular für Serveradresse und Port und gibt die Eingabefelder für einen
     * neuen Versuch frei.
     */
    private void verbindungsfenster() {
        verbindet = false;
        verbindungsseite.eingabenSperren(false);
        fenster.setTitle(hostAdressen == null ? "Beitreten" : "Eigener Client");
        JPanel seite = new JPanel(new BorderLayout());
        seite.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        seite.add(verbindungsseite.getPanel(), BorderLayout.CENTER);
        fenster.setContentPane(seite);
        fenster.setSize(400, 270);
        fenster.setLocationRelativeTo(null);
        fenster.revalidate();
        fenster.repaint();
    }

    /**
     * Prüft Adresse und Port und verhindert parallele Verbindungsversuche. Ein {@link SwingWorker}
     * öffnet die Verbindung im Hintergrund, damit das Fenster bedienbar bleibt. Anschließend
     * wechselt die Oberfläche in den Warteraum oder zeigt die Fehlermeldung.
     */
    private void verbinden() {
        if (verbindet || client != null) return;
        String ip = verbindungsseite.getServerIP().trim();
        if (ip.isEmpty()) {
            JOptionPane.showMessageDialog(fenster, "Bitte die IP-Adresse des Hosts eingeben.");
            return;
        }
        final int zielPort;
        try {
            zielPort = Integer.parseInt(verbindungsseite.getPortText().trim());
            if (zielPort < 1 || zielPort > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(fenster, "Der Port muss zwischen 1 und 65535 liegen.");
            return;
        }

        verbindet = true;
        verbindungsseite.eingabenSperren(true);
        fenster.setTitle("Verbinde mit " + ip + " …");
        new SwingWorker<Client1, Void>() {
            /**
             * Öffnet die TCP-Verbindung außerhalb des Swing-Ereignisthreads.
             *
             * @return den Client, dessen Verbindungsstatus anschließend geprüft wird
             */
            protected Client1 doInBackground() { return new Client1(ip, zielPort); }

            /** Wertet das Ergebnis des Verbindungsversuchs auf dem Swing-Ereignisthread aus. */
            protected void done() {
                try {
                    client = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    System.err.println(e.getCause());
                }
                if (client == null || !client.isConnected()) {
                    zurueck("Keine Verbindung zu " + ip + " auf Port " + zielPort
                            + ". Prüfe die Adresse und ob der Server läuft.");
                    return;
                }
                verbindungsseite.zeigeVerbunden();
                spielStarten();
            }
        }.execute();
    }

    /**
     * Richtet nach dem Verbindungsaufbau den Warteraum und die Nachrichtenverarbeitung ein. Bei
     * der Farbanfrage wird das Formular eingeblendet. Eine abgelehnte Farbe kann erneut gewählt
     * werden.
     *
     * <p>Der Wechsel zum Brett erfolgt bei einer Aktualisierung des Zugstands, wenn auch die
     * Farben vorliegen. Die Prüfung {@code aktiv != client} hält verspätete Antworten einer alten
     * Verbindung aus der neuen Partie heraus. Ein Timer prüft alle 500 ms die Verbindung und
     * wartet höchstens zehn Sekunden auf die erste Netzmeldung.</p>
     */
    protected void spielStarten() {
        Client1 aktiv = client;
        farbAuswahl = null;
        farbeGesendet = false;
        farbeBestaetigt = false;
        serverAntwort = false;
        farbenEmpfangen = false;
        JPanel warten = new JPanel(new GridLayout(0, 1, 0, 8));
        warten.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        wartestand = new JLabel("Warte auf Antwort des Servers …");
        warten.add(wartestand);
        if (hostAdressen != null) {
            warten.add(new JLabel("Adresse für die Mitspieler · Port " + port));
            JTextField adressen = new JTextField(hostAdressen);
            adressen.setEditable(false);
            warten.add(adressen);
        }
        JButton verlassen = new JButton("Verbindung trennen");
        verlassen.addActionListener(e -> zurueck(null));
        warten.add(verlassen);
        fenster.setTitle(hostAdressen == null ? "Warteraum" : "Warteraum · Host");
        fenster.setContentPane(warten);
        fenster.setSize(480, 240);
        fenster.revalidate();
        fenster.repaint();

        // Farben und Zugstand treffen über dieselbe TCP-Verbindung ein.
        // Die Netzmeldungen und ZugPanel-Antworten werden auf dem Swing-Thread verarbeitet.
        final NetzAnsicht[] ansicht = new NetzAnsicht[1];
        aktiv.beiNetzmeldung(text -> {
            if (aktiv != client) return;
            serverAntwort = true;
            if (text.equals("NETZ:VOLL")) {
                zurueck("Alle Plätze sind belegt. Die Runde läuft bereits.");
            } else if (text.equals("NETZ:ABBRUCH")) {
                zurueck("Ein Spieler hat die Verbindung getrennt. Bitte alle neu verbinden.");
            } else if (text.equals("NETZ:FARBE?")) {
                if (farbAuswahl != null || farbeBestaetigt) return;
                farbAuswahl = new FarbAuswahl();
                farbAuswahl.setBestaetigungsAktion(farbe -> {
                    if (aktiv != client || farbeGesendet || farbeBestaetigt) return;
                    farbeGesendet = true;
                    farbAuswahl.zeigeFehler("Warte auf Bestätigung des Servers …");
                    aktiv.send("NETZ:FARBE:" + farbAuswahl.getHexFarbe());
                });
                farbseiteAnzeigen(fenster, farbAuswahl, "Wähle deine Spielerfarbe", () -> zurueck(null));
            } else if (text.startsWith("NETZ:FARBFEHLER:")) {
                farbeGesendet = false;
                if (farbAuswahl != null && !farbeBestaetigt) {
                    farbAuswahl.zeigeFehler(text.substring("NETZ:FARBFEHLER:".length()));
                }
            } else if (text.startsWith("NETZ:FARBE_OK:")) {
                if (farbeBestaetigt) return;
                farbeBestaetigt = true;
                fenster.setTitle(hostAdressen == null ? "Warteraum" : "Warteraum · Host");
                wartestand.setText("Farbe bestätigt · warte auf Mitspieler …");
                fenster.setContentPane(warten);
                fenster.setSize(480, 240);
                fenster.setLocationRelativeTo(null);
                fenster.revalidate();
                fenster.repaint();
            } else if (text.startsWith("NETZ:WARTEN:")) {
                String[] werte = text.split("[:]");
                if (werte.length == 5) wartestand.setText("Verbunden: " + werte[2] + "/"
                        + werte[3] + " · Farben gewählt: " + werte[4] + "/" + werte[3]);
            } else if (text.startsWith("NETZ:FARBEN:")) {
                String[] werte = text.split("[:]", -1);
                if (werte.length != 6 || ansicht[0] == null) return;
                Color[] farben = new Color[4];
                for (int b = 0; b < 4; b++) {
                    String hex = werte[b + 2];
                    if (hex.equals("-")) continue;
                    if (!hex.matches("#[0-9a-fA-F]{6}")) return;
                    farben[b] = Color.decode(hex);
                }
                for (int b = 0; b < 4; b++) {
                    if (farben[b] != null) ansicht[0].setSpielerfarbe(b, farben[b]);
                }
                farbenEmpfangen = true;
            }
        });
        ZugPanel panel = aktiv.getZugPanel();
        NetzAnsicht spiel = new NetzAnsicht(panel);
        ansicht[0] = spiel;
        panel.beiAenderung(() -> {
            if (aktiv != client || panel.getStand() < 0 || !farbenEmpfangen) return;
            aktiv.setPlayerNumber(panel.getEigeneBahn());
            spiel.aktualisieren();
            if (fenster.getContentPane() == spiel) return;
            fenster.setTitle("Netzwerkspiel · Bahn " + (panel.getEigeneBahn() + 1)
                    + (hostAdressen == null ? "" : " · Host"));
            spielAnzeigen(fenster, spiel);
        });

        long anfang = System.nanoTime();
        pruefung = new Timer(500, e -> {
            if (aktiv != client) return;
            if (!aktiv.isConnected()) {
                zurueck("Verbindung zum Server getrennt.");
            } else if (!serverAntwort
                    && System.nanoTime() - anfang > 10000000000L) {
                zurueck("Keine Antwort. Nutzt auf allen PCs dieselbe Version.");
            }
        });
        pruefung.start();
    }

    /**
     * Stoppt die Verbindungsprüfung, meldet den Nachrichtenempfänger ab und schließt den Client.
     * Anschließend erscheint wieder das Verbindungsformular.
     *
     * @param grund anzuzeigender Hinweis oder {@code null} bei freiwilligem Verlassen
     */
    private void zurueck(String grund) {
        if (pruefung != null) pruefung.stop();
        if (client != null) {
            client.beiNetzmeldung(null);
            client.close();
            client = null;
        }
        verbindungsfenster();
        if (grund != null) JOptionPane.showMessageDialog(fenster, grund);
    }
}