package my_project.model;

import KAGO_framework.model.abitur.netz.Client;
import my_project.view.ZugPanel;
import javax.swing.SwingUtilities;
import java.util.function.Consumer;

/**
 * Verbindet die Swing-Oberfläche mit dem Spielserver. Zugstände gehen an das {@link ZugPanel},
 * Meldungen zur Verbindung und zur Farbauswahl an den registrierten Empfänger. Eine Verbindung
 * kann so beide Arten von Nachrichten übertragen.
 */
public class Client1 extends Client {
    private volatile ZugPanel zugPanel;
    private volatile Consumer<String> netzMeldung;
    private int playerNumber = -1;

    /**
     * Versucht, eine TCP-Verbindung zum Spielserver aufzubauen. Der Aufrufer kann den Erfolg über
     * {@code isConnected()} prüfen.
     *
     * @param ip IP-Adresse oder Rechnername des Hosts
     * @param port TCP-Port des Spielservers
     */
    public Client1(String ip, int port) {
        super(ip, port);
    }

    /**
     * Legt fest, wer die Meldungen für Warteraum und Farbauswahl auf dem Swing-Ereignisthread
     * verarbeitet.
     *
     * @param empfaenger Aktion für Nachrichten mit dem Präfix {@code NETZ:} oder {@code null} zum
     *     Abmelden
     */
    public void beiNetzmeldung(Consumer<String> empfaenger) {
        netzMeldung = empfaenger;
    }

    /**
     * Erstellt beim ersten Aufruf das Bedienfeld und meldet den Client mit {@code ZUG:STATUS} an.
     * Dadurch ist das Panel bereits vorhanden, wenn die erste Antwort eintrifft. Diese Methode
     * wird auf dem Swing-Ereignisthread aufgerufen.
     *
     * @return das für diese Verbindung gemeinsam genutzte Zugpanel
     */
    public ZugPanel getZugPanel() {
        if (zugPanel == null) {
            zugPanel = new ZugPanel(this::send);
            // Server1 erwartet diese Anmeldung vor der Farbauswahl.
            send("ZUG:STATUS");
        }
        return zugPanel;
    }

    /**
     * Bietet die empfangene Zeile zuerst dem Zugpanel an. Erkennt es keinen Zugstand, werden
     * Meldungen mit {@code NETZ:} zur späteren Verarbeitung auf dem Swing-Ereignisthread
     * eingeplant.
     *
     * @param text vollständige Nachrichtenzeile des Servers ohne Zeilenumbruch
     */
    @Override
    public void processMessage(String text) {
        ZugPanel panel = zugPanel;
        if (panel != null && panel.empfangen(text)) return;
        Consumer<String> empfaenger = netzMeldung;
        if (empfaenger != null && (text.startsWith("NETZ|") || text.startsWith("NETZ:"))) {
            SwingUtilities.invokeLater(() -> empfaenger.accept(text));
        }
    }

    /**
     * Speichert die vom Spielstand zugewiesene Bahn für diesen Client.
     *
     * @param nummer interner Bahnindex von 0 bis 3
     */
    public void setPlayerNumber(int nummer) { playerNumber = nummer; }
    public int getPlayerNumber() { return playerNumber; }
}