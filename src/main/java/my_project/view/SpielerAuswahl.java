package my_project.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.*;

/**
 * Fragt die Anzahl der Spieler für eine lokale Partie oder eine vom eigenen Rechner aus gehostete
 * Runde ab. Beim Hosten zählt der Gastgeber als Spieler mit.
 */
public class SpielerAuswahl {
    private JPanel hauptPanel;
    private JLabel titelLabel;
    private JButton zweiSpielerButton;
    private JButton dreiSpielerButton;
    private JButton vierSpielerButton;
    private JButton zurueckButton;

    /**
     * Passt die Frage an den Spielmodus an und übergibt die gewählte Anzahl an die Startaktion.
     * Ein Klick auf eine Zahl ruft die Aktion mit 2, 3 oder 4 auf.
     *
     * @param imNetz {@code true} beim Hosten, {@code false} bei einer lokalen Partie
     * @param starten Aktion, die die gewählte Gesamtspielerzahl entgegennimmt
     * @param zurueck Aktion zum Wechsel auf die vorherige Menüseite
     */
    public SpielerAuswahl(boolean imNetz, IntConsumer starten, Runnable zurueck) {
        if (hauptPanel == null) formOhneCompiler();
        if (imNetz) {
            titelLabel.setText("Wie viele Spieler insgesamt (inkl. Host)?");
        } else {
            titelLabel.setText("Wie viele Spieler an diesem PC?");
        }
        zweiSpielerButton.addActionListener(e -> starten.accept(2));
        dreiSpielerButton.addActionListener(e -> starten.accept(3));
        vierSpielerButton.addActionListener(e -> starten.accept(4));
        zurueckButton.addActionListener(e -> zurueck.run());
    }

    /**
     * Stellt das Formular für die Einbindung ins Startmenü bereit.
     *
     * @return Panel mit der Auswahl für zwei bis vier Spieler
     */
    public JPanel getPanel() {
        return hauptPanel;
    }

    /**
     * Ordnet die drei Auswahlknöpfe und die Zurück-Schaltfläche an, wenn das IntelliJ-Formular
     * fehlt.
     */
    private void formOhneCompiler() {
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel auswahl = new JPanel(new GridLayout(1, 3, 10, 0));
        auswahl.add(zweiSpielerButton);
        auswahl.add(dreiSpielerButton);
        auswahl.add(vierSpielerButton);
        hauptPanel.add(titelLabel, BorderLayout.NORTH);
        hauptPanel.add(auswahl, BorderLayout.CENTER);
        hauptPanel.add(zurueckButton, BorderLayout.SOUTH);
    }
}