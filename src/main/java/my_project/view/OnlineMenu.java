package my_project.view;

import java.awt.GridLayout;
import javax.swing.*;

/**
 * Bietet das Eröffnen einer eigenen Netzwerkpartie und den Beitritt zu einem vorhandenen Server
 * an. Die aufrufende Menüseite legt die Aktionen der drei Knöpfe fest.
 */
public class OnlineMenu {
    private JPanel hauptPanel;
    private JLabel titelLabel;
    private JButton hostenButton;
    private JButton beitretenButton;
    private JButton zurueckButton;

    /**
     * Verknüpft die Schaltflächen mit den vom Startmenü übergebenen Aktionen.
     *
     * @param hosten öffnet die Auswahl der Gesamtspielerzahl
     * @param beitreten öffnet den Verbindungsdialog
     * @param zurueck wechselt zur Startseite
     */
    public OnlineMenu(Runnable hosten, Runnable beitreten, Runnable zurueck) {
        if (hauptPanel == null) formOhneCompiler();
        hostenButton.addActionListener(e -> hosten.run());
        beitretenButton.addActionListener(e -> beitreten.run());
        zurueckButton.addActionListener(e -> zurueck.run());
    }

    /**
     * Stellt die fertig eingerichtete Menüseite bereit.
     *
     * @return Panel mit den drei Aktionen des Netzwerkmenüs
     */
    public JPanel getPanel() {
        return hauptPanel;
    }

    /**
     * Erstellt Überschrift und Schaltflächen, falls IntelliJ das Formular nicht eingebunden hat.
     */
    private void formOhneCompiler() {
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        hauptPanel.add(titelLabel);
        hauptPanel.add(hostenButton);
        hauptPanel.add(beitretenButton);
        hauptPanel.add(zurueckButton);
    }
}