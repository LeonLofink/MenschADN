package my_project.zug;

import KAGO_framework.model.abitur.datenstrukturen.Edge;
import KAGO_framework.model.abitur.datenstrukturen.Graph;
import KAGO_framework.model.abitur.datenstrukturen.List;
import KAGO_framework.model.abitur.datenstrukturen.Vertex;

/** Die Nummern beschreiben Felder auf dem Brett, keine Pixelpositionen. */
public final class FeldGraph {
    private final Graph graph = new Graph();
    private final Vertex[] felder = new Vertex[72];

    public FeldGraph() {
        for (int i = 0; i < felder.length; i++) {
            felder[i] = new Vertex(String.valueOf(i));
            graph.addVertex(felder[i]);
        }
        for (int i = 0; i < 40; i++) {
            verbinde(i, (i + 1) % 40);
        }
        for (int bahn = 0; bahn < 4; bahn++) {
            int abzweig = (start(bahn) + 39) % 40;
            for (int i = 0; i < 4; i++) {
                verbinde(haus(bahn, i), start(bahn));
                verbinde(i == 0 ? abzweig : ziel(bahn, i - 1), ziel(bahn, i));
            }
        }
    }

    private void verbinde(int von, int nach) {
        graph.addEdge(new Edge(felder[von], felder[nach], 1));
    }

    // Bahn 0 links, 1 oben, 2 rechts, 3 unten. Jede Bahn hat vier Figuren.
    public static int start(int bahn) { return 10 * bahn; }
    public static int ziel(int bahn, int platz) { return 40 + 4 * bahn + platz; }
    public static int haus(int bahn, int figur) { return 56 + 4 * bahn + figur; }

    /** Liefert -1, wenn die Figur das letzte Zielfeld überschreiten würde. */
    public int weiter(int feld, int bahn) {
        if (bahn < 0 || bahn > 3 || feld < 0 || feld >= felder.length) return -1;
        if (feld >= 56 && (feld - 56) / 4 != bahn) return -1;
        if (feld >= 40 && feld < 56 && (feld - 40) / 4 != bahn) return -1;

        // KAGO speichert ungerichtete Kanten. Beim Einfügen steht der Ausgang
        // immer an Index 0. So lassen sich rückwärts laufende Kanten überspringen.
        List<Edge> kanten = graph.getEdges(felder[feld]);
        kanten.toFirst();
        int vorwaerts = -1;
        while (kanten.hasAccess()) {
            Vertex[] paar = kanten.getContent().getVertices();
            if (paar[0] == felder[feld]) {
                int nach = Integer.parseInt(paar[1].getID());
                if (nach == ziel(bahn, 0)) return nach;
                if (nach < 40 || feld >= 40) vorwaerts = nach;
            }
            kanten.next();
        }
        return vorwaerts;
    }
}