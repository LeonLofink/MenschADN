package my_project.view;

import javax.swing.*;

public class VerbindungsFenster {

    private JPanel hauptPanel;
    private JTextField ipFeld;
    private JTextField portFeld;
    private JButton verbindenButton;
    private JLabel JLabelIP;
    private JLabel JLabelPort;

    public JPanel getPanel() {
        return hauptPanel;
    }

    public String getServerIP() {
        return ipFeld.getText();
    }

    public String getPortText() {
        return portFeld.getText();
    }

    public void setVerbindungsAktion(Runnable aktion) {
        verbindenButton.addActionListener(e -> aktion.run());
        ipFeld.addActionListener(e -> aktion.run());
        portFeld.addActionListener(e -> aktion.run());
    }

    public void eingabenSperren(boolean sperren) {
        ipFeld.setEnabled(!sperren);
        portFeld.setEnabled(!sperren);
        verbindenButton.setEnabled(!sperren);
    }

    public void zeigeFehler(String nachricht) {
        System.err.println(nachricht);
    }

    public void zeigeHinweis(String nachricht) {
        System.out.println(nachricht);
    }

    public void zeigeVerbunden() {
        System.out.println("Verbindung hergestellt.");
    }
}