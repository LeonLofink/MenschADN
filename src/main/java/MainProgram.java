import my_project.control.UIController;
import my_project.model.Server1;

import javax.swing.SwingUtilities;

public class MainProgram {

    public static void main(String[] args) {

        // Server starten:
        // serverStarten();

        // Client-Verbindungsfenster starten:
        clientStarten();
    }

    private static void serverStarten() {
        Server1 server = new Server1(6666);

        if (!server.isOpen()) {
            System.err.println(
                    "Server konnte nicht starten. Ist Port 6666 bereits belegt?"
            );

            server.close();
            //Warum Server.close ?
            return;
        }

        System.out.println(
                "Server wartet auf Verbindungen an Port 6666."
        );

        Runtime.getRuntime().addShutdownHook(
                new Thread(server::close, "Server-beenden")
        );
    }

    private static void clientStarten() {
        SwingUtilities.invokeLater(() -> {
            UIController uiController = new UIController();
            uiController.starten();
        });
    }
}