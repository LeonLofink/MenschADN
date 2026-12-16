import KAGO_framework.control.MainController;
import my_project.control.UIController;
import my_project.model.Server1;
import my_project.view.StartMenue;
import javax.swing.*;
import java.net.*;
import java.util.Enumeration;
import java.util.StringJoiner;

public class MainProgram {
    private static final int PORT = 6666;

    public static void main(String[] args) {
        MainController.startFramework();
        //menue();
    }

    private static void menue() {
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

    private static boolean hosten(int anzahl, int port) {
        if (serverStarten(anzahl, port) == null) {
            JOptionPane.showMessageDialog(null, "Serverstart fehlgeschlagen. Prüfe, ob Port "
                    + port + " frei ist.", "Server", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        new UIController(lokaleAdressen(), port).starten();
        return true;
    }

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