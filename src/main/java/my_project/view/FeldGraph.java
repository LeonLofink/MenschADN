package my_project.view;

import KAGO_framework.model.abitur.datenstrukturen.Edge;
import KAGO_framework.model.abitur.datenstrukturen.Graph;
import KAGO_framework.model.abitur.datenstrukturen.List;
import KAGO_framework.model.abitur.datenstrukturen.Vertex;

/**
 * Beschreibt das Spielbrett durch 72 Knoten des Abitur-Graphen. Die Felder 0 bis 39 bilden den
 * Rundweg, 40 bis 55 die vier Zielreihen und 56 bis 71 die Hausplätze. Eine Bahn umfasst den
 * Start, das Haus und die Zielreihe eines Spielers.
 *
 * <p>Die Kanten des Abitur-Graphen sind ungerichtet. Deshalb speichert die Klasse beim Anlegen der
 * Kanten das Ausgangsfeld immer als ersten Endpunkt. {@link #weiter(int, int)} nutzt diese
 * Reihenfolge für die Laufrichtung.</p>
 */
public class FeldGraph {
    // 0 bis 39 Laufbahn, 40 bis 55 Zielreihen, 56 bis 71 Häuser.
    private final Graph graph = new Graph();
    private final Vertex[] felder = new Vertex[72];

    /**
     * Legt für jede Feldnummer einen Knoten an, schließt den Rundweg von 39 nach 0 und verbindet
     * anschließend die Häuser und Zielreihen der vier Bahnen mit dem Rundweg.
     */
    public FeldGraph() {
        for (int i = 0; i < felder.length; i++) {
            felder[i] = new Vertex(String.valueOf(i));
            graph.addVertex(felder[i]);
        }

        // Der letzte Knoten der Laufbahn führt wieder zum ersten.
        for (int i = 0; i < 39; i++) {
            verbinde(i, i + 1);
        }
        verbinde(39, 0);

        for (int bahn = 0; bahn < 4; bahn++) {
            hausAnschliessen(bahn);
            zielreiheAnschliessen(bahn);
        }
    }

    /**
     * Legt eine Kante mit dem Gewicht 1 an. Die Reihenfolge ihrer Endpunkte legt fest, in welche
     * Richtung die Figur später laufen darf.
     *
     * @param von Feldnummer vor dem Schritt
     * @param nach Feldnummer nach dem Schritt
     */
    private void verbinde(int von, int nach) {
        graph.addEdge(new Edge(felder[von], felder[nach], 1));
    }

    /**
     * Verbindet jeden der vier Hausplätze mit dem gemeinsamen Startfeld der Bahn. Dadurch reicht
     * beim Heraussetzen ein Schritt im Graphen.
     *
     * @param bahn Index der Bahn von 0 bis 3
     */
    private void hausAnschliessen(int bahn) {
        for (int figur = 0; figur < 4; figur++) {
            verbinde(haus(bahn, figur), start(bahn));
        }
    }

    /**
     * Verzweigt vom Feld unmittelbar vor dem eigenen Start in die Zielreihe und verbindet deren
     * vier Plätze von außen nach innen. Bei Bahn 0 liegt der Eingang hinter Feld 39.
     *
     * @param bahn Index der Bahn von 0 bis 3
     */
    private void zielreiheAnschliessen(int bahn) {
        // Der Eingang liegt genau ein Feld vor dem eigenen Start.
        int vorher = start(bahn) - 1;
        if (vorher < 0) {
            vorher = 39;
        }
        for (int platz = 0; platz < 4; platz++) {
            int naechstes = ziel(bahn, platz);
            verbinde(vorher, naechstes);
            vorher = naechstes;
        }
    }

    /**
     * Bestimmt das Startfeld auf dem Rundweg. Benachbarte Starts liegen zehn Felder auseinander.
     *
     * @param bahn Index der Bahn von 0 bis 3
     * @return Startfeld 0, 10, 20 oder 30
     */
    public static int start(int bahn) {
        return bahn * 10;
    }

    /**
     * Berechnet die Feldnummer eines Platzes in der eigenen Zielreihe.
     *
     * @param bahn Index der Bahn von 0 bis 3
     * @param platz Zielplatz von 0 am Eingang bis 3 in der Mitte
     * @return Feldnummer von 40 bis 55
     */
    public static int ziel(int bahn, int platz) {
        return 40 + bahn * 4 + platz;
    }

    /**
     * Berechnet den festen Hausplatz einer Figur. Dorthin kehrt sie auch beim Schlagen zurück.
     *
     * @param bahn Index der Bahn von 0 bis 3
     * @param figur Figurenindex von 0 bis 3
     * @return Feldnummer von 56 bis 71
     */
    public static int haus(int bahn, int figur) {
        return 56 + bahn * 4 + figur;
    }

    /**
     * Prüft, ob ein Feld zum gemeinsamen Rundweg oder zu den eigenen Haus- und Zielfeldern gehört.
     * Die Belegung durch Figuren bleibt dabei unberücksichtigt.
     *
     * @param feld zu prüfende Feldnummer
     * @param bahn Bahn der betrachteten Figur
     * @return {@code true}, wenn die Bahn das Feld grundsätzlich verwenden darf
     */
    private boolean erlaubt(int feld, int bahn) {
        if (feld < 0 || feld >= felder.length || bahn < 0 || bahn > 3) {
            return false;
        }
        if (feld < 40) {
            return true;
        }
        boolean eigenesZiel = feld >= ziel(bahn, 0) && feld <= ziel(bahn, 3);
        boolean eigenesHaus = feld >= haus(bahn, 0) && feld <= haus(bahn, 3);
        return eigenesZiel || eigenesHaus;
    }

    /**
     * Ermittelt den nächsten Schritt in Laufrichtung. Am eigenen Zieleingang hat die Abzweigung in
     * die Zielreihe Vorrang. Andere Bahnen folgen dort dem Rundweg. So führt Feld 39 für Bahn 0 zu
     * Feld 40, für Bahn 1 dagegen zu Feld 0.
     *
     * <p>Ob der Weg durch eine Figur blockiert ist, prüft die Zuglogik getrennt. Dadurch kann auch
     * die Brettansicht dieselbe Wegberechnung für ihre Vorschau nutzen.</p>
     *
     * @param feld aktuelle Feldnummer
     * @param bahn Bahn der Figur von 0 bis 3
     * @return nächste Feldnummer oder {@code -1} bei ungültigem Ausgangspunkt oder am Ende des
     *     Weges
     */
    public int weiter(int feld, int bahn) {
        if (!erlaubt(feld, bahn)) {
            return -1;
        }

        List<Edge> kanten = graph.getEdges(felder[feld]);
        kanten.toFirst();
        int naechstesFeld = -1;
        while (kanten.hasAccess()) {
            Vertex[] enden = kanten.getContent().getVertices();
            // Der Graph ist ungerichtet. Wir haben die Kanten immer
            // in Laufrichtung angelegt. Deshalb gehen wir nur von 0 nach 1.
            if (enden[0] == felder[feld]) {
                int nach = Integer.parseInt(enden[1].getID());
                if (nach == ziel(bahn, 0)) {
                    return nach; // An der eigenen Abzweigung ins Ziel gehen.
                }
                if (erlaubt(nach, bahn)) {
                    naechstesFeld = nach;
                }
            }
            kanten.next();
        }
        return naechstesFeld;
    }
}