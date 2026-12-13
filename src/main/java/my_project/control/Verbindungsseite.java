package my_project.control;
//Muss das my_project.view sein?
//Muss das my_project.view sein?
//Muss das my_project.view sein?
//Muss das my_project.view sein?//Muss das my_project.view sein?
//Muss das my_project.view sein?
//Muss das my_project.view sein?
//Muss das my_project.view sein?//Muss das my_project.view sein?
//Muss das my_project.view sein?



import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;

public class Verbindungsseite extends JPanel {

    private final JTextField ipFeld = new JTextField(20);
    private final JTextField portFeld = new JTextField("6666", 20);
    private final JButton verbindenButton = new JButton("Verbinden");

    public Verbindungsseite() {
        setLayout(new GridLayout(3, 1));

        ipFeld.setName("serverIp");
        portFeld.setName("serverPort");
        verbindenButton.setName("verbinden");

        add(ipFeld);
        add(portFeld);
        add(verbindenButton);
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