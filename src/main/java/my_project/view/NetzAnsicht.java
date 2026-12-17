package my_project.view;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Fasst das {@link BrettAnsicht Spielbrett}, das {@link ZugPanel}, die Positionstabelle und die
 * Anzeige der Rundensiege in einem Fenster zusammen. Dieselbe Ansicht wird im lokalen Spiel und im
 * Netzwerk verwendet.
 */
public class NetzAnsicht extends JPanel {
    private final ZugPanel panel;
    private final BrettAnsicht brett;
    private final JLabel siegerAnzeige = new JLabel("", SwingConstants.CENTER);
    private final JLabel siegeAnzeige = new JLabel("", SwingConstants.CENTER);
    private final JButton neueRundeButton = new JButton("Neue Runde starten");
    private final DefaultTableModel stand = new DefaultTableModel(
            new String[]{"Bahn", "Figur 1", "Figur 2", "Figur 3", "Figur 4"}, 0) {
        /**
         * Schützt die angezeigten Positionen vor manuellen Änderungen in der Tabelle.
         *
         * @param zeile Index der Tabellenzeile
         * @param spalte Index der Tabellenspalte
         * @return immer {@code false}, da die Positionen aus dem Spielstand stammen
         */
        @Override public boolean isCellEditable(int zeile, int spalte) { return false; }
    };

    private JPanel hauptPanel;
    private JPanel brettPanel;
    private JLabel spielerLabel;
    private JPanel zugBereich;
    private JScrollPane tabellenScrollPane;
    private JTable spielerTabelle;

    /**
     * Verbindet Brett und Bedienelemente mit dem übergebenen Zugpanel. Die Tabelle zeigt die
     * Figurenpositionen aller teilnehmenden Bahnen. Der Knopf für eine neue Runde erscheint erst
     * nach einem Sieg.
     *
     * @param panel gemeinsame Quelle für Positionen, Zugrechte und Siege
     */
    public NetzAnsicht(ZugPanel panel) {
        super(new BorderLayout());
        this.panel = panel;
        if (hauptPanel == null) formOhneCompiler();

        brett = new BrettAnsicht(panel);
        brettPanel.add(brett, BorderLayout.CENTER);
        zugBereich.add(panel, BorderLayout.CENTER);
        add(hauptPanel, BorderLayout.CENTER);

        spielerTabelle.setModel(stand);
        if (panel.istLokal()) {
            spielerTabelle.getColumnModel().getColumn(0).setHeaderValue("Spieler");
            spielerLabel.setFont(spielerLabel.getFont().deriveFont(Font.BOLD, 18f));
        }
        spielerLabel.setText("Warte auf den Zugstand …");
        spielerTabelle.setRowHeight(26);
        spielerTabelle.getTableHeader().setReorderingAllowed(false);
        spielerTabelle.setFocusable(false);
        spielerTabelle.setRowSelectionAllowed(false);
        spielerTabelle.setPreferredScrollableViewportSize(new Dimension(380, 106));
        tabellenScrollPane.setBorder(BorderFactory.createTitledBorder("Positionen aller Spieler"));

        siegerAnzeige.setFont(new Font("Arial", Font.BOLD, 24));
        siegerAnzeige.setForeground(new Color(20, 140, 50));
        siegerAnzeige.setVisible(false);

        JPanel unten = new JPanel(new GridLayout(3, 1, 0, 5));

        neueRundeButton.setVisible(false);

        neueRundeButton.addActionListener(e -> {
            panel.neueRundeAnfordern();
        });

        unten.add(siegerAnzeige);
        unten.add(siegeAnzeige);
        unten.add(neueRundeButton);

        add(unten, BorderLayout.SOUTH);
    }

    /**
     * Übergibt die bestätigte Farbe an die Brettansicht, die das Figurenbild dieser Bahn neu
     * einfärbt.
     *
     * @param bahn Bahnindex von 0 bis 3
     * @param farbe Spielerfarbe für diese Bahn
     */
    public void setSpielerfarbe(int bahn, Color farbe) {
        brett.setSpielerfarbe(bahn, farbe);
    }

    /**
     * Liest die Daten aus dem Zugpanel, stößt das Neuzeichnen des Bretts an und baut die Tabelle
     * für alle belegten Bahnen neu auf. Lokal zeigt die Tabelle fortlaufende Spielernummern, im
     * Netzwerk die Bahnnummern.
     *
     * <p>Sobald ein Gewinner feststeht, erscheinen sein Name und die Möglichkeit, eine neue Runde
     * anzufordern. Ob alle Figuren im Ziel stehen, hat die Partie bereits geprüft.</p>
     */
    public void aktualisieren() {
        brett.repaint();
        int ich = panel.getEigeneBahn();
        int gewinner = panel.getGewinner();
        int[] siege = panel.getSiege();
        String text = "Bisherige Siege: ";

        for (int b = 0; b < 4; b++) {
            if (panel.getFeld(b, 0) == -1) {
                continue;
            }

            if (!text.equals("Bisherige Siege: ")) {
                text += " | ";
            }

            if (panel.istLokal()) {
                text += "Spieler " + panel.spielerNummer(b) + ": " + siege[b];
            } else {
                text += "Spieler " + (b + 1) + ": " + siege[b];
            }
        }

        siegeAnzeige.setText(text);
        siegeAnzeige.setText(text);
        neueRundeButton.setVisible(gewinner != -1);

        // Die ZugPartie hat den Sieg bereits geprüft und die Gewinnerbahn gesendet.
        siegerAnzeige.setVisible(gewinner != -1);
        if (gewinner != -1) {
            String name = panel.istLokal()
                    ? "Spieler " + panel.spielerNummer(gewinner)
                    : "Spieler auf Bahn " + (gewinner + 1);
            siegerAnzeige.setText(name + " hat gewonnen!");
            spielerLabel.setText("Spiel beendet");
        } else if (panel.istLokal()) {
            spielerLabel.setText("Spieler " + panel.spielerNummer(ich) + " ist am Zug");
        } else {
            spielerLabel.setText("Deine Bahn · " + (ich + 1));
        }

        stand.setRowCount(0);
        for (int b = 0; b < 4; b++) {
            if (panel.getFeld(b, 0) == -1) continue;
            String[] zeile = new String[5];
            zeile[0] = panel.istLokal()
                    ? panel.spielerNummer(b) + (b == ich && gewinner == -1 ? " (dran)" : "")
                    : (b + 1) + (b == ich ? " (du)" : "");
            for (int f = 0; f < 4; f++) {
                zeile[f + 1] = ZugPanel.feldname(panel.getFeld(b, f));
            }
            stand.addRow(zeile);
        }
    }

    /**
     * Erstellt die Anordnung aus Brett, Zugbereich und Tabelle in Java, falls das
     * IntelliJ-Formular beim Erstellen des Programms nicht eingebunden wurde.
     */
    private void formOhneCompiler() {
        hauptPanel = new JPanel(new BorderLayout(15, 0));
        hauptPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        brettPanel = new JPanel(new BorderLayout());
        spielerLabel = new JLabel();
        zugBereich = new JPanel(new BorderLayout());
        spielerTabelle = new JTable();
        tabellenScrollPane = new JScrollPane(spielerTabelle);
        JPanel spalte = new JPanel(new BorderLayout(0, 10));
        spalte.setPreferredSize(new Dimension(386, 500));
        spalte.add(spielerLabel, BorderLayout.NORTH);
        spalte.add(zugBereich, BorderLayout.CENTER);
        spalte.add(tabellenScrollPane, BorderLayout.SOUTH);
        hauptPanel.add(brettPanel, BorderLayout.CENTER);
        hauptPanel.add(spalte, BorderLayout.EAST);
    }
}