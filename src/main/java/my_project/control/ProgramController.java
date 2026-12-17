package my_project.control;

import KAGO_framework.control.ViewController;
import my_project.model.GameBoard;
import my_project.model.Server1;
import my_project.view.StartMenu;

import javax.swing.*;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.StringJoiner;

/**
 * Verbindet den Start des KAGO-Frameworks mit dem Swing-Menü. Nach der Wahl des Spielmodus
 * übernimmt der {@link UIController} die weiteren Fensterwechsel. Beim Hosten startet dieser
 * Controller zusätzlich den Server.
 */
public class ProgramController {

    private final ViewController viewController;
    private GameBoard gameboard;
    private static final int PORT = 6666;

    /**
     * Speichert die vom Framework übergebene Fenstersteuerung.
     *
     * @param viewController von KAGO erzeugte Steuerung des Standardfensters
     */
    public ProgramController(ViewController viewController){
        this.viewController = viewController;
    }

    /** Öffnet beim einmaligen Startaufruf des Frameworks das Menü zur Wahl des Spielmodus. */
    public void startProgram() {
        menue();
    }

    /**
     * Wird von KAGO bei jedem Bildwechsel aufgerufen. Die Zugsteuerung reagiert auf Eingaben und
     * Nachrichten, daher bleibt dieser Aufruf im Spiel leer.
     *
     * @param dt Zeit seit dem vorherigen Bild in Sekunden
     */
    public void updateProgram(double dt){

    }

    /**
     * Verknüpft die drei Aktionen des Startmenüs mit der lokalen Farbauswahl, dem Serverstart und
     * dem Verbindungsfenster. Schlägt das Hosten fehl, bleibt das Menü offen.
     */
    private void menue() {
        JFrame fenster = new JFrame("Mensch ärgere dich nicht");
        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenster.setContentPane(new StartMenu(
                anzahl -> {
                    UIController.lokalStarten(anzahl);
                    fenster.dispose();
                },
                anzahl -> {
                    if (hosten(anzahl, PORT)) fenster.dispose();
                },
                () -> {
                    new UIController().starten();
                    fenster.dispose();
                }));
        fenster.setSize(420, 230);
        fenster.setMinimumSize(fenster.getSize());
        fenster.setLocationRelativeTo(null);
        fenster.setVisible(true);
    }

    /**
     * Startet den Server und öffnet auf demselben Rechner den Client für den Host. Bei einem
     * Fehler erscheint ein Hinweis im Menü.
     *
     * @param anzahl Anzahl aller Spieler einschließlich Host
     * @param port TCP-Port des Servers
     * @return {@code true}, sobald der Server läuft und der Start des Clients angestoßen wurde
     */
    private boolean hosten(int anzahl, int port) {
        if (serverStarten(anzahl, port) == null) {
            JOptionPane.showMessageDialog(null, "Serverstart fehlgeschlagen. Prüfe, ob Port "
                    + port + " frei ist.", "Server", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        new UIController(lokaleAdressen(), port).starten();
        return true;
    }

    /**
     * Öffnet den Server erst nach Prüfung der Eingaben. Bei Erfolg sorgt eine beim Beenden der JVM
     * ausgeführte Aktion dafür, dass der Server geschlossen wird.
     *
     * @param anzahl Spielerzahl von 2 bis 4
     * @param port TCP-Port von 1 bis 65535
     * @return den geöffneten Server oder {@code null}, wenn die Eingaben ungültig sind oder sich
     *     der Port nicht öffnen lässt
     */
    private Server1 serverStarten(int anzahl, int port) {
        if (anzahl < 2 || anzahl > 4 || port < 1 || port > 65535) {
            System.err.println("Bitte 2 bis 4 Spieler und einen gültigen Port eingeben.");
            return null;
        }
        Server1 server = new Server1(port, anzahl);
        if (!server.isOpen()) {
            server.close();
            System.err.println("Port " + port + " kann nicht geöffnet werden.");
            return null;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "Server-beenden"));
        System.out.println("Server bereit. Port " + port + " : Spieler " + anzahl + " : " + lokaleAdressen());
        return server;
    }

    /**
     * Sucht auf aktiven Netzwerkkarten nach IPv4-Adressen für die Mitspieler. Loopback- und
     * Link-Local-Adressen werden ausgelassen. Bei mehreren Netzwerkkarten können mehrere Adressen
     * erscheinen.
     *
     * @return eine durch Kommas getrennte Liste oder einen Hinweis auf {@code ipconfig}, falls die
     *     Suche keine Adresse liefert
     */
    private String lokaleAdressen() {
        StringJoiner liste = new StringJoiner(", ");
        try {
            Enumeration<NetworkInterface> karten = NetworkInterface.getNetworkInterfaces();
            while (karten != null && karten.hasMoreElements()) {
                NetworkInterface karte = karten.nextElement();
                if (karte.isLoopback() || !karte.isUp()) continue;
                Enumeration<InetAddress> adressen = karte.getInetAddresses();
                while (adressen.hasMoreElements()) {
                    InetAddress ip = adressen.nextElement();
                    if (ip instanceof Inet4Address && !ip.isLinkLocalAddress()) liste.add(ip.getHostAddress());
                }
            }
        } catch (SocketException e) {
            System.err.println(e.getMessage());
        }
        return liste.length() > 0 ? liste.toString() : "IPv4-Adresse mit ipconfig prüfen";
    }
}
