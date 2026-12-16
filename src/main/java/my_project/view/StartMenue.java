package my_project.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.*;

/** Nur die Auswahl. Erst nach der letzten Entscheidung startet eine Partie. */
public final class StartMenue extends JPanel {
    private final IntConsumer lokal;
    private final IntConsumer hosten;
    private final Runnable beitreten;

    public StartMenue(IntConsumer lokal, IntConsumer hosten, Runnable beitreten) {
        super(new BorderLayout(0, 14));
        this.lokal = lokal;
        this.hosten = hosten;
        this.beitreten = beitreten;
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        startseite();
    }

    private void startseite() {
        seite("Wie möchtet ihr spielen?",
                knopf("Lokal", () -> spielerzahl(false)),
                knopf("Online", this::online));
    }

    private void online() {
        seite("Online im selben Netzwerk",
                knopf("Hosten und mitspielen", () -> spielerzahl(true)),
                knopf("Beitreten", beitreten),
                knopf("Zurück", this::startseite));
    }

    private void spielerzahl(boolean imNetz) {
        IntConsumer starten = imNetz ? hosten : lokal;
        JPanel auswahl = new JPanel(new GridLayout(1, 3, 8, 0));
        for (int i = 2; i <= 4; i++) {
            final int anzahl = i;
            auswahl.add(knopf(i + " Spieler", () -> starten.accept(anzahl)));
        }
        seite(imNetz ? "Wie viele Spieler insgesamt (inkl. Host)?" : "Wie viele Spieler an diesem PC?",
                auswahl, knopf("Zurück", imNetz ? this::online : this::startseite));
    }

    private JButton knopf(String text, Runnable aktion) {
        JButton button = new JButton(text);
        button.addActionListener(e -> aktion.run());
        return button;
    }

    private void seite(String frage, JComponent... elemente) {
        removeAll();
        add(new JLabel(frage, SwingConstants.CENTER), BorderLayout.NORTH);
        JPanel inhalt = new JPanel(new GridLayout(0, 1, 0, 8));
        for (JComponent element : elemente) inhalt.add(element);
        add(inhalt, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}