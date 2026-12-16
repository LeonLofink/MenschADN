package my_project.zug;

import KAGO_framework.model.abitur.datenstrukturen.Edge;
import KAGO_framework.model.abitur.datenstrukturen.Graph;
import KAGO_framework.model.abitur.datenstrukturen.List;
import KAGO_framework.model.abitur.datenstrukturen.Vertex;

public class FeldGraph {
    // 0 bis 39 Laufbahn, 40 bis 55 Zielreihen, 56 bis 71 Häuser.
    private final Graph graph = new Graph();
    private final Vertex[] felder = new Vertex[72];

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

    private void verbinde(int von, int nach) {
        graph.addEdge(new Edge(felder[von], felder[nach], 1));
    }

    private void hausAnschliessen(int bahn) {
        for (int figur = 0; figur < 4; figur++) {
            verbinde(haus(bahn, figur), start(bahn));
        }
    }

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

    // Bahnen und Figuren werden intern ab 0 gezählt.
    public static int start(int bahn) {
        return bahn * 10;
    }

    public static int ziel(int bahn, int platz) {
        return 40 + bahn * 4 + platz;
    }

    public static int haus(int bahn, int figur) {
        return 56 + bahn * 4 + figur;
    }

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

    // Gibt das nächste Feld zurück. -1 bedeutet, dass es keinen Weg mehr gibt.
    public int weiter(int feld, int bahn) {
        if (!erlaubt(feld, bahn)) {
            return -1;
        }

        List<Edge> kanten = graph.getEdges(felder[feld]);
        kanten.toFirst();
        int naechstesFeld = -1;
        while (kanten.hasAccess()) {
            Vertex[] enden = kanten.getContent().getVertices();
            // Der Abi-Graph ist ungerichtet. Wir haben die Kanten immer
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