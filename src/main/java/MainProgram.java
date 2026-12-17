import KAGO_framework.control.MainController;
import my_project.control.UIController;
import my_project.model.Server1;
import my_project.view.StartMenu;
import javax.swing.*;
import java.net.*;
import java.util.Enumeration;
import java.util.StringJoiner;

/**
 * Startet das Spiel über das KAGO-Framework. Der aktive Startweg führt über den ViewController zu
 * {@link my_project.control.ProgramController#startProgram()}. Die privaten Menümethoden in dieser
 * Klasse gehören zu einem zweiten, derzeit auskommentierten Startweg.
 */
public class MainProgram {
    private static final int PORT = 6666;

    /**
     * Übergibt den Programmstart an KAGO. Das Framework richtet die Oberfläche auf dem
     * Ereignisthread von Swing ein.
     *
     * @param args Kommandozeilenargumente, die das Spiel derzeit ignoriert
     */
    public static void main(String[] args) {
        MainController.startFramework();
        //menue();
    }

    /**
     * Öffnet das alternative Startmenü für eine lokale Partie, das Hosten oder den Beitritt. Bei
     * einem fehlgeschlagenen Serverstart bleibt das Menü geöffnet.
     */
    private static void menue() {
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
     * Versucht, eine LAN-Partie anzulegen, und öffnet bei Erfolg den Client des Hosts.
     *
     * @param anzahl Gesamtzahl der Spieler einschließlich Host
     * @param port TCP-Port des Servers
     * @return {@code true}, wenn der Server gestartet und der eigene Client aufgerufen wurde
     */
    private static boolean hosten(int anzahl, int port) {
        if (serverStarten(anzahl, port) == null) {
            JOptionPane.showMessageDialog(null, "Serverstart fehlgeschlagen. Prüfe, ob Port "
                    + port + " frei ist.", "Server", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        new UIController(lokaleAdressen(), port).starten();
        return true;
    }

    /**
     * Prüft Spielerzahl und Port, öffnet den Server und registriert eine Aktion, die ihn beim
     * Beenden der JVM schließt.
     *
     * @param anzahl gewünschte Spielerzahl von 2 bis 4
     * @param port TCP-Port von 1 bis 65535
     * @return den geöffneten Server oder {@code null} bei ungültigen Angaben oder belegtem Port
     */
    private static Server1 serverStarten(int anzahl, int port) {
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
        System.out.println("Server bereit. Port " + port + " | Spieler " + anzahl + " | " + lokaleAdressen());
        return server;
    }

    /**
     * Sammelt IPv4-Adressen aktiver Netzwerkkarten. Die lokale Rückschleife und Adressen, die nur
     * für das direkt angeschlossene Netz gelten (Link-Local), werden ausgelassen.
     *
     * @return durch Kommas getrennte Adressen oder einen Hinweis auf {@code ipconfig}, falls keine
     *     gefunden wurde
     */
    private static String lokaleAdressen() {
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