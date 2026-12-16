package my_project.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.*;

public class StartMenu extends JPanel {
    private JPanel hauptPanel;
    private JButton lokalButton;
    private JButton onlineButton;
    private JLabel titelLabel;

    private final IntConsumer lokal;
    private final IntConsumer hosten;
    private final Runnable beitreten;

    public StartMenu(IntConsumer lokal, IntConsumer hosten, Runnable beitreten) {
        super(new BorderLayout());
        this.lokal = lokal;
        this.hosten = hosten;
        this.beitreten = beitreten;

        if (hauptPanel == null) formOhneCompiler();
        lokalButton.addActionListener(e -> spielerzahl(false));
        onlineButton.addActionListener(e -> online());
        startseite();
    }

    private void startseite() {
        anzeigen(hauptPanel);
    }

    private void online() {
        OnlineMenu menue = new OnlineMenu(() -> spielerzahl(true), beitreten, this::startseite);
        anzeigen(menue.getPanel());
    }

    private void spielerzahl(boolean imNetz) {
        SpielerAuswahl auswahl;
        if (imNetz) {
            auswahl = new SpielerAuswahl(true, hosten, this::online);
        } else {
            auswahl = new SpielerAuswahl(false, lokal, this::startseite);
        }
        anzeigen(auswahl.getPanel());
    }

    private void anzeigen(JPanel seite) {
        removeAll();
        add(seite, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Nur für Builds ohne IntelliJs Form-Compiler.
    private void formOhneCompiler() {
        hauptPanel = new JPanel(new BorderLayout(0, 10));
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        titelLabel = new JLabel("Wie möchten Sie spielen?", SwingConstants.CENTER);
        lokalButton = new JButton("Lokal");
        onlineButton = new JButton("Online");
        JPanel knoepfe = new JPanel(new GridLayout(1, 2, 10, 0));
        knoepfe.add(lokalButton);
        knoepfe.add(onlineButton);
        hauptPanel.add(titelLabel, BorderLayout.NORTH);
        hauptPanel.add(knoepfe, BorderLayout.CENTER);
    }
}