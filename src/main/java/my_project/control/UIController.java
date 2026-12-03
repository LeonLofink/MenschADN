package my_project.control;

import KAGO_framework.control.MainController;
import my_project.model.Client1;
import my_project.view.VerbindungsFenster;

import javax.swing.JFrame;
import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
public class UIController {

    private final VerbindungsFenster verbindungsseite;


    private JFrame fenster;
    private volatile Client1 client;

    private boolean verbindet;

    public UIController() {
        verbindungsseite = new VerbindungsFenster();

        // Button und Enter-Taste mit der Verbindungsmethode verknüpfen.
        verbindungsseite.setVerbindungsAktion(this::verbinden);
    }

    public void starten() {
        if (fenster != null) {
            return;
        }

        // Verbindung beim Beenden des Programms schließen.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (client != null) {
                client.close();
            }
        }, "Client-beenden"));

        fenster = new JFrame("Mensch ärgere dich nicht – Verbinden");

        fenster.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

// Das im GUI-Designer erstellte Hauptpanel anzeigen.
        fenster.setContentPane(verbindungsseite.getPanel());

        fenster.setSize(
                my_project.Config.WINDOW_WIDTH,
                my_project.Config.WINDOW_HEIGHT
        );

        fenster.setMinimumSize(fenster.getSize());
        fenster.setLocationRelativeTo(null);
        fenster.setVisible(true);
    }

    private void verbinden() {

        // Mehrere gleichzeitige Verbindungsversuche verhindern.
        if (verbindet) {
            return;
        }

        String ip = verbindungsseite.getServerIP().trim();

        if (ip.isEmpty()) {
            verbindungsseite.zeigeFehler(
                    "Bitte die IP-Adresse oder den Rechnernamen "
                            + "des Servers eingeben."
            );

            return;
        }

        final int port;

        try {
            port = Integer.parseInt(
                    verbindungsseite.getPortText().trim()
            );

            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            verbindungsseite.zeigeFehler(
                    "Bitte einen gültigen Port zwischen 1 und 65535 eingeben."
            );

            return;
        }

        verbindet = true;

        verbindungsseite.eingabenSperren(true);

        verbindungsseite.zeigeHinweis(
                "Verbindung wird aufgebaut … Das kann einen Moment dauern."
        );

        // Verbindung im Hintergrund aufbauen,
        // damit das Fenster währenddessen bedienbar bleibt.
        new SwingWorker<Client1, Void>() {

            @Override
            protected Client1 doInBackground() {
                return new Client1(ip, port);
            }

            @Override
            protected void done() {
                Client1 neuerClient;

                try {
                    neuerClient = get();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    verbindungFehlgeschlagen();
                    return;

                } catch (ExecutionException e) {
                    verbindungFehlgeschlagen();
                    return;
                }

                if (!neuerClient.isConnected()) {
                    neuerClient.close();
                    verbindungFehlgeschlagen();
                    return;
                }

                // Verbindung nach dem Schließen des Startfensters behalten.
                client = neuerClient;

                verbindungsseite.zeigeVerbunden();

                spielStarten();
            }

        }.execute();
    }

    private void verbindungFehlgeschlagen() {
        verbindet = false;

        verbindungsseite.eingabenSperren(false);

        verbindungsseite.zeigeFehler(
                "Keine Verbindung möglich. Prüfe IP und Port, "
                        + "ob der Server läuft und ob die Verbindung "
                        + "im Netzwerk erlaubt ist."
        );
    }

    protected void spielStarten() {
        MainController.startFramework();

        if (fenster != null) {
            fenster.dispose();
        }
    }

    public Client1 getClient() {
        return client;
    }

}