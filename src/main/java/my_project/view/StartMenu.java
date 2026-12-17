package my_project.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.*;

/**
 * Steuert die Navigation zwischen Startseite, Netzwerkmenü und Spielerzahl im selben Fenster. Die
 * Aktionen zum Starten einer Partie erhält das Menü beim Erzeugen aus der Programmsteuerung.
 */
public class StartMenu extends JPanel {
    private JPanel hauptPanel;
    private JButton lokalButton;
    private JButton onlineButton;
    private JLabel titelLabel;

    private final IntConsumer lokal;
    private final IntConsumer hosten;
    private final Runnable beitreten;

    /**
     * Verknüpft die Wahl des Spielmodus mit den Unterseiten und zeigt zuerst die Startseite an.
     *
     * @param lokal startet eine lokale Partie mit der gewählten Anzahl von Spielern
     * @param hosten startet eine Netzwerkpartie mit der Gesamtspielerzahl einschließlich Host
     * @param beitreten öffnet das Fenster zum Beitritt zu einem Server
     */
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

    /** Zeigt die Auswahl zwischen lokalem Spiel und Netzwerkspiel an. */
    private void startseite() {
        anzeigen(hauptPanel);
    }

    /**
     * Öffnet das Netzwerkmenü. Wer hostet, wählt anschließend die Spielerzahl. Wer beitritt, kann
     * direkt die Verbindungsdaten eingeben.
     */
    private void online() {
        OnlineMenu menue = new OnlineMenu(() -> spielerzahl(true), beitreten, this::startseite);
        anzeigen(menue.getPanel());
    }

    /**
     * Wählt für den aktuellen Spielmodus die passende Startaktion und das Ziel der
     * Zurück-Schaltfläche aus.
     *
     * @param imNetz {@code true} für das Hosten, {@code false} für eine lokale Partie
     */
    private void spielerzahl(boolean imNetz) {
        SpielerAuswahl auswahl;
        if (imNetz) {
            auswahl = new SpielerAuswahl(true, hosten, this::online);
        } else {
            auswahl = new SpielerAuswahl(false, lokal, this::startseite);
        }
        anzeigen(auswahl.getPanel());
    }

    /**
     * Tauscht die aktuelle Menüseite aus. Swing berechnet danach die Anordnung der Komponenten neu
     * und zeichnet die Ansicht erneut.
     *
     * @param seite Panel der nächsten Menüseite
     */
    private void anzeigen(JPanel seite) {
        removeAll();
        add(seite, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /**
     * Baut die Startseite mit den beiden Spielmodi auf, falls das IntelliJ-Formular nicht
     * eingebunden wurde.
     */
    private void formOhneCompiler() {
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel knoepfe = new JPanel(new GridLayout(1, 2, 10, 0));
        knoepfe.add(lokalButton);
        knoepfe.add(onlineButton);
        hauptPanel.add(titelLabel, BorderLayout.NORTH);
        hauptPanel.add(knoepfe, BorderLayout.CENTER);
    }
}