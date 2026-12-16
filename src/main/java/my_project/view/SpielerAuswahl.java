package my_project.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.*;

public class SpielerAuswahl {
    private JPanel hauptPanel;
    private JLabel titelLabel;
    private JButton zweiSpielerButton;
    private JButton dreiSpielerButton;
    private JButton vierSpielerButton;
    private JButton zurueckButton;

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

    public JPanel getPanel() {
        return hauptPanel;
    }

    // Nur für Builds ohne IntelliJs Form-Compiler.
    private void formOhneCompiler() {
        hauptPanel = new JPanel(new BorderLayout(0, 10));
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        titelLabel = new JLabel("", SwingConstants.CENTER);
        zweiSpielerButton = new JButton("2 Spieler");
        dreiSpielerButton = new JButton("3 Spieler");
        vierSpielerButton = new JButton("4 Spieler");
        zurueckButton = new JButton("Zurück");
        JPanel auswahl = new JPanel(new GridLayout(1, 3, 10, 0));
        auswahl.add(zweiSpielerButton);
        auswahl.add(dreiSpielerButton);
        auswahl.add(vierSpielerButton);
        hauptPanel.add(titelLabel, BorderLayout.NORTH);
        hauptPanel.add(auswahl, BorderLayout.CENTER);
        hauptPanel.add(zurueckButton, BorderLayout.SOUTH);
    }
}