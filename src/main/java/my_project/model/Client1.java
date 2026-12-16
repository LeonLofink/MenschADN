package my_project.model;

import KAGO_framework.model.abitur.netz.Client;
import my_project.view.ZugPanel;
import javax.swing.SwingUtilities;
import java.util.function.Consumer;

public class Client1 extends Client {
    private volatile ZugPanel zugPanel;
    private volatile Consumer<String> netzMeldung;
    private int playerNumber = -1;

    public Client1(String ip, int port) {
        super(ip, port);
    }

    public void beiNetzmeldung(Consumer<String> empfaenger) {
        netzMeldung = empfaenger;
    }

    // Auf dem Swing-Thread aufrufen. Erst anmelden, sobald das Panel existiert.
    public ZugPanel getZugPanel() {
        if (zugPanel == null) {
            zugPanel = new ZugPanel(this::send);
            // Server1 erwartet diese Anmeldung vor der Farbauswahl.
            send("ZUG|STATUS");
        }
        return zugPanel;
    }

    @Override
    public void processMessage(String text) {
        ZugPanel panel = zugPanel;
        if (panel != null && panel.empfangen(text)) return;
        Consumer<String> empfaenger = netzMeldung;
        if (empfaenger != null && (text.startsWith("NETZ|") || text.startsWith("NETZ:"))) {
            SwingUtilities.invokeLater(() -> empfaenger.accept(text));
        }
    }

    public void setPlayerNumber(int nummer) { playerNumber = nummer; }
    public int getPlayerNumber() { return playerNumber; }
}