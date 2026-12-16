package my_project.control;

import my_project.model.Client1;
import my_project.model.ZugPartie;
import my_project.view.VerbindungsFenster;
import my_project.view.ZugPanel;
import my_project.view.NetzAnsicht;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

public class UIController {
    private final VerbindungsFenster verbindungsseite = new VerbindungsFenster();
    private final String hostAdressen;
    private final int port;
    private JFrame fenster;
    private volatile Client1 client;
    private boolean verbindet;
    private Timer pruefung;
    private JLabel wartestand;

    public UIController() { this(null, 6666); }

    public UIController(String hostAdressen, int port) {
        this.hostAdressen = hostAdressen;
        this.port = port;
        verbindungsseite.setVerbindungsAktion(this::verbinden);
        if (hostAdressen != null) verbindungsseite.vorbelegen("127.0.0.1", port);
    }

    /** Ein gemeinsames Fenster ohne Client, Server oder Verbindungsdialog. */
    public static void lokalStarten(int anzahl) {
        ZugPartie partie = ZugPartie.lokal(anzahl);
        ZugPanel panel = ZugPanel.lokal(partie::lokalAusfuehren);
        NetzAnsicht spiel = new NetzAnsicht(panel);
        panel.beiAenderung(spiel::aktualisieren);
        panel.standAnfordern();

        JFrame fenster = new JFrame("Lokales Spiel · " + anzahl + " Spieler");
        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        spielAnzeigen(fenster, spiel);
        fenster.setVisible(true);
    }

    private static void spielAnzeigen(JFrame fenster, NetzAnsicht spiel) {
        fenster.setContentPane(spiel);
        Rectangle platz = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        fenster.setSize(Math.min(1100, platz.width), Math.min(720, platz.height));
        fenster.setLocationRelativeTo(null);
        fenster.revalidate();
        fenster.repaint();
    }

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
            protected Client1 doInBackground() { return new Client1(ip, zielPort); }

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

    protected void spielStarten() {
        Client1 aktiv = client;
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

        aktiv.beiNetzmeldung(text -> {
            if (aktiv != client) return;
            if (text.equals("NETZ:VOLL")) {
                zurueck("Alle Plätze sind belegt. Die Runde läuft bereits.");
            } else if (text.equals("NETZ:ABBRUCH")) {
                zurueck("Ein Spieler hat die Verbindung getrennt. Bitte alle neu verbinden.");
            } else if (text.startsWith("NETZ:WARTEN:")) {
                String[] werte = text.split("[:]");
                if (werte.length == 4) wartestand.setText("Verbunden · " + werte[2] + " von "
                        + werte[3] + " Spielern. Warte auf Mitspieler …");
            }
        });
        ZugPanel panel = aktiv.getZugPanel();
        NetzAnsicht spiel = new NetzAnsicht(panel);
        panel.beiAenderung(() -> {
            if (aktiv != client) return;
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
            } else if (panel.getStand() < 0 && wartestand.getText().startsWith("Warte auf Antwort")
                    && System.nanoTime() - anfang > 10000000000L) {
                zurueck("Keine Antwort. Nutzt auf allen PCs dieselbe Version.");
            }
        });
        pruefung.start();
    }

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

    public Client1 getClient() { return client; }
}