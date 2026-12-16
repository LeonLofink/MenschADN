package my_project.control;

import KAGO_framework.control.ViewController;
import my_project.model.GameBoard;
import my_project.model.Server1;
import my_project.view.StartMenue;

import javax.swing.*;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.StringJoiner;

/**
 * Ein Objekt der Klasse ProgramController dient dazu das Programm zu steuern.
 * Hinweise:
 * - Der Konstruktor sollte nicht geändert werden.
 * - Sowohl die startProgram()- als auch die updateProgram(...)-Methoden müssen vorhanden sein und ihre Signatur sollte
 *   nicht geändert werden
 * - Zusätzliche Methoden sind natürlich gar kein Problem
 */
public class ProgramController {

    //Attribute


    // Referenzen
    private final ViewController viewController;  // diese Referenz soll auf ein Objekt der Klasse viewController zeigen. Über dieses Objekt wird das Fenster gesteuert.
    private GameBoard gameboard; // deklariert eine Referenz für ein Objekt der Klasse House
    private static final int PORT = 6666;

    /**
     * Konstruktor
     * Dieser legt das Objekt der Klasse ProgramController an, das den Programmfluss steuert.
     * Damit der ProgramController auf das Fenster zugreifen kann, benötigt er eine Referenz auf das Objekt
     * der Klasse viewController. Diese wird als Parameter übergeben.
     * @param viewController das viewController-Objekt des Programms
     */
    public ProgramController(ViewController viewController){
        this.viewController = viewController;
    }

    /**
     * Diese Methode wird genau ein mal nach Programmstart aufgerufen. Hier sollte also alles geregelt werden,
     * was zu diesem Zeipunkt passieren muss.
     */
    public void startProgram() {
        menue();
    }

    /**
     * Diese Methode wird vom ViewController-Objekt automatisch mit jedem Frame aufgerufen (ca. 60mal pro Sekunde)
     * @param dt Zeit seit letztem Frame in Sekunden
     */
    public void updateProgram(double dt){

    }

    private void menue() {
        JFrame fenster = new JFrame("Mensch ärgere dich nicht");
        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenster.setContentPane(new StartMenue(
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

    private boolean hosten(int anzahl, int port) {
        if (serverStarten(anzahl, port) == null) {
            JOptionPane.showMessageDialog(null, "Serverstart fehlgeschlagen. Prüfe, ob Port "
                    + port + " frei ist.", "Server", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        new UIController(lokaleAdressen(), port).starten();
        return true;
    }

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
     *
     * @return lokale IP-Adresse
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
