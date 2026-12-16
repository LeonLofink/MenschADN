package my_project.view;

import java.awt.GridLayout;
import javax.swing.*;

public class OnlineMenu {
    private JPanel hauptPanel;
    private JLabel titelLabel;
    private JButton hostenButton;
    private JButton beitretenButton;
    private JButton zurueckButton;

    public OnlineMenu(Runnable hosten, Runnable beitreten, Runnable zurueck) {
        if (hauptPanel == null) formOhneCompiler();
        hostenButton.addActionListener(e -> hosten.run());
        beitretenButton.addActionListener(e -> beitreten.run());
        zurueckButton.addActionListener(e -> zurueck.run());
    }

    public JPanel getPanel() {
        return hauptPanel;
    }

    // Nur für Builds ohne IntelliJs Form-Compiler.
    private void formOhneCompiler() {
        hauptPanel = new JPanel(new GridLayout(4, 1, 0, 10));
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        titelLabel = new JLabel("Online spielen", SwingConstants.CENTER);
        hostenButton = new JButton("Hosten und mitspielen");
        beitretenButton = new JButton("Beitreten");
        zurueckButton = new JButton("Zurück");
        hauptPanel.add(titelLabel);
        hauptPanel.add(hostenButton);
        hauptPanel.add(beitretenButton);
        hauptPanel.add(zurueckButton);
    }
}