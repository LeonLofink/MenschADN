package my_project.view;

import java.awt.*;
import java.net.URL;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Das vorhandene Brettbild und die synchronisierten Positionen im selben Fenster. */
public final class NetzAnsicht extends JPanel {
    private final ZugPanel panel;
    private final JLabel eigeneBahn = new JLabel();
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
        URL bild = NetzAnsicht.class.getResource("/graphic/Original.png");
        if (bild == null) {
            add(spalte, BorderLayout.CENTER);
            return;
        }
        Image vorlage = new ImageIcon(bild).getImage();
        add(new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int seite = Math.min(getWidth(), getHeight());
                Graphics2D grafik = (Graphics2D) g.create();
                grafik.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                grafik.drawImage(vorlage, (getWidth()-seite)/2, (getHeight()-seite)/2,
                        seite, seite, this);
                grafik.dispose();
            }
        }, BorderLayout.CENTER);
        add(spalte, BorderLayout.EAST);
    }

    public void aktualisieren() {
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
    }
}