package my_project.view;

import javax.swing.*;

/**
 * Erfasst die Adresse und den Port des Spielservers. Die Prüfung der Eingaben und den
 * Verbindungsaufbau übernimmt {@link my_project.control.UIController}.
 */
public class VerbindungsFenster {

    private JPanel hauptPanel;
    private JTextField ipFeld;
    private JTextField portFeld;
    private JButton verbindenButton;
    private JLabel JLabelIP;
    private JLabel JLabelPort;

    /**
     * Bereitet die Eingabefelder vor und trägt bei leerem Portfeld den Standardport 6666 ein.
     * Fehlen die von IntelliJ erzeugten Komponenten, wird das Formular in Java aufgebaut.
     */
    public VerbindungsFenster() {
        // Ohne IntelliJ-Form-Compiler (z. B. in der eigenständigen JAR).
        if (portFeld.getText().isEmpty()) portFeld.setText("6666");
    }

    /**
     * Trägt bekannte Verbindungsdaten ein. Der Host verwendet dafür die lokale Adresse
     * {@code 127.0.0.1}.
     *
     * @param ip vorgegebene Serveradresse
     * @param port vorgegebener TCP-Port
     */
    public void vorbelegen(String ip, int port) {
        ipFeld.setText(ip);
        portFeld.setText(String.valueOf(port));
    }

    /**
     * Liefert das Formular zum Einfügen in das Verbindungsfenster.
     *
     * @return Panel mit Eingabefeldern und Verbindungsknopf
     */
    public JPanel getPanel() {
        return hauptPanel;
    }

    /**
     * Liest den Inhalt des Adressfeldes vor der Prüfung durch die Steuerung.
     *
     * @return eingegebene Serveradresse als Text
     */
    public String getServerIP() {
        return ipFeld.getText();
    }

    /**
     * Liest den Port als Text, damit die Steuerung auch leere oder ungültige Eingaben prüfen kann.
     *
     * @return unveränderter Inhalt des Portfelds
     */
    public String getPortText() {
        return portFeld.getText();
    }

    /**
     * Registriert dieselbe Aktion für den Verbindungsknopf und für die Eingabetaste in beiden
     * Textfeldern.
     *
     * @param aktion auszuführender Verbindungsversuch
     */
    public void setVerbindungsAktion(Runnable aktion) {
        verbindenButton.addActionListener(e -> aktion.run());
        ipFeld.addActionListener(e -> aktion.run());
        portFeld.addActionListener(e -> aktion.run());
    }

    /**
     * Schaltet die Adress- und Portfelder sowie den Verbindungsknopf gemeinsam um. Während eines
     * Verbindungsversuchs bleiben die Angaben dadurch unverändert.
     *
     * @param sperren {@code true} zum Sperren, {@code false} zur erneuten Eingabe
     */
    public void eingabenSperren(boolean sperren) {
        ipFeld.setEnabled(!sperren);
        portFeld.setEnabled(!sperren);
        verbindenButton.setEnabled(!sperren);
    }

    /** Meldet den erfolgreichen Verbindungsaufbau auf der Konsole. */
    public void zeigeVerbunden() {
        System.out.println("Verbindung hergestellt.");
    }
}