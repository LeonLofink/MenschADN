package my_project.view;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Das vorhandene Brettbild und die synchronisierten Positionen im selben Fenster. */
public  class NetzAnsicht extends JPanel {
    private final ZugPanel panel;
    private final BrettAnsicht brett;
    private final JLabel eigeneBahn = new JLabel();
    private final JLabel siegerAnzeige = new JLabel("", SwingConstants.CENTER);
    private final DefaultTableModel stand = new DefaultTableModel(
            new String[]{"Bahn", "Figur 1", "Figur 2", "Figur 3", "Figur 4"}, 0) {
        @Override public boolean isCellEditable(int zeile, int spalte) { return false; }
    };

    public NetzAnsicht(ZugPanel panel) {
        super(new BorderLayout(15, 0));
        this.panel = panel;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel spalte = new JPanel(new BorderLayout(0, 10));
        spalte.setPreferredSize(new Dimension(386, 500));
        spalte.add(eigeneBahn, BorderLayout.NORTH);
        spalte.add(panel, BorderLayout.CENTER);
        JTable tabelle = new JTable(stand);
        if (panel.istLokal()) {
            tabelle.getColumnModel().getColumn(0).setHeaderValue("Spieler");
            eigeneBahn.setFont(eigeneBahn.getFont().deriveFont(Font.BOLD, 18f));
        }
        tabelle.setRowHeight(26);
        tabelle.getTableHeader().setReorderingAllowed(false);
        tabelle.setFocusable(false);
        tabelle.setRowSelectionAllowed(false);
        tabelle.setPreferredScrollableViewportSize(new Dimension(380, 106));
        JScrollPane liste = new JScrollPane(tabelle);
        liste.setBorder(BorderFactory.createTitledBorder("Positionen aller Spieler"));
        spalte.add(liste, BorderLayout.SOUTH);
        brett = new BrettAnsicht(panel);
        add(brett, BorderLayout.CENTER);
        add(spalte, BorderLayout.EAST);
        siegerAnzeige.setFont(new Font("Arial", Font.BOLD, 24));
        siegerAnzeige.setForeground(new Color(20, 140, 50));
        siegerAnzeige.setVisible(false);

        add(siegerAnzeige, BorderLayout.SOUTH);
    }

    // Schnittstelle für die spätere lokale und Netzwerk-Farbauswahl.
    public void setSpielerfarbe(int bahn, Color farbe) {
        brett.setSpielerfarbe(bahn, farbe);
    }

    public void aktualisieren() {
        brett.repaint();
        int ich = panel.getEigeneBahn();
        eigeneBahn.setText(panel.istLokal() ? "Spieler " + panel.spielerNummer(ich) + " ist am Zug"
                : "Deine Bahn · " + (ich + 1));
        stand.setRowCount(0);
        for (int b = 0; b < 4; b++) {
            if (panel.getFeld(b, 0) == -1) continue;
            String[] zeile = new String[5];
            zeile[0] = panel.istLokal()
                    ? panel.spielerNummer(b) + (b == ich ? " (dran)" : "")
                    : (b + 1) + (b == ich ? " (du)" : "");
            for (int f = 0; f < 4; f++) {
                zeile[f + 1] = ZugPanel.feldname(panel.getFeld(b, f));
            }
            stand.addRow(zeile);
        }
        for (int b = 0; b < 4; b++) {
            if (panel.getFeld(b, 0) != -1) {

                boolean alleImZiel = true;

                for (int f = 0; f < 4; f++) {
                    int position = panel.getFeld(b, f);

                    if (position < 40 || position >= 56) {
                        alleImZiel = false;
                        break;
                    }
                }

                if (alleImZiel) {
                    String name = panel.istLokal()
                            ? "Spieler " + panel.spielerNummer(b)
                            : "Spieler auf Bahn " + (b + 1);

                    siegerAnzeige.setText(name + " hat gewonnen!");
                    siegerAnzeige.setVisible(true);
                    break;
                }
            }
        }
    }
}