package my_project.view;

import javax.swing.*;

public class VerbindungsFenster {

    private JPanel hauptPanel;
    private JTextField ipFeld;
    private JTextField portFeld;
    private JButton verbindenButton;
    private JLabel JLabelIP;
    private JLabel JLabelPort;

    public VerbindungsFenster() {
        // Ohne IntelliJ-Form-Compiler (z. B. in der eigenständigen JAR).
        if (hauptPanel == null) {
            hauptPanel = new JPanel(new java.awt.GridLayout(5, 1, 0, 5));
            JLabelIP = new JLabel("IP-Adresse");
            JLabelPort = new JLabel("Port");
            ipFeld = new JTextField(22);
            portFeld = new JTextField(22);
            verbindenButton = new JButton("Verbinden");
            hauptPanel.add(JLabelIP);
            hauptPanel.add(ipFeld);
            hauptPanel.add(JLabelPort);
            hauptPanel.add(portFeld);
            hauptPanel.add(verbindenButton);
        }
        if (portFeld.getText().isEmpty()) portFeld.setText("6666");
    }

    public void vorbelegen(String ip, int port) {
        ipFeld.setText(ip);
        portFeld.setText(String.valueOf(port));
    }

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