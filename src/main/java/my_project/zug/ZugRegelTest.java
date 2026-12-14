package my_project.zug;

public final class ZugRegelTest {
    private static void pruefe(boolean richtig, String fall) {
        if (!richtig) throw new AssertionError(fall);
    }

    private static ZugLogik folge(boolean[] bahnen, int... wuerfe) {
        int[] index = {0};
        return new ZugLogik(bahnen, 0, () -> wuerfe[index[0]++]);
    }

    private static void zug(ZugLogik spiel, int b, int f) {
        pruefe(spiel.wuerfeln(b), "Wurf für Bahn " + b);
        pruefe(spiel.bewegen(b, f), "Zug der Figur " + f);
    }

    public static void main(String[] args) {
        FeldGraph graph = new FeldGraph();
        for (int b = 0; b < 4; b++) {
            for (int f = 0; f < 4; f++) {
                pruefe(graph.weiter(56 + 4*b + f, b) == 10*b, "Ausgang");
            }
            int position = 10*b;
            for (int i = 1; i < 40; i++) {
                position = graph.weiter(position, b);
                pruefe(position == (10*b+i) % 40, "Richtung oder fremdes Ziel");
            }
            for (int i = 0; i < 4; i++) {
                position = graph.weiter(position, b);
                pruefe(position == 40 + 4*b + i, "Falsche Zielreihe");
            }
            pruefe(graph.weiter(position, b) == -1, "Zielende");
        }
        boolean[] zwei = {true, false, true, false};
        boolean[] allein = {true, false, false, false};
        ZugLogik s = folge(zwei, 1, 2, 4, 6, 3);
        pruefe(!s.wuerfeln(2), "Fremder Spieler");
        pruefe(!s.bewegen(0, 0), "Ziehen vor dem Würfeln");
        pruefe(s.wuerfeln(0) && s.wuerfeln(0) && s.getAmZug() == 0, "Drei Versuche");
        pruefe(s.wuerfeln(0) && s.getAmZug() == 2, "Unbesetzte Bahn überspringen");
        pruefe(s.wuerfeln(2) && !s.wuerfeln(2), "Kein doppelter Wurf");
        pruefe(!s.bewegen(0, 0) && !s.bewegen(2, 4), "Ungültige Auswahl");
        pruefe(s.bewegen(2, 3) && s.getFeld(2, 3) == 20, "Vierte Figur heraussetzen");
        pruefe(!s.bewegen(2, 3) && s.darfWuerfeln(2), "Sechs gibt einen neuen Wurf");
        zug(s, 2, 3);
        pruefe(s.getFeld(2, 3) == 23 && s.getAmZug() == 0, "Nach drei Feldern Wechsel");

        s = folge(allein, 6, 4, 6, 4, 5);
        zug(s, 0, 0);
        zug(s, 0, 0);
        pruefe(s.wuerfeln(0) && !s.darfZiehen(0, 0), "Heraussetzen hat Vorrang");
        pruefe(s.bewegen(0, 1), "Zweite Figur");
        pruefe(s.wuerfeln(0) && !s.bewegen(0, 1), "Eigenes Feld blockiert");
        pruefe(s.bewegen(0, 0) && s.getFeld(0, 0) == 8, "Alternativer Zug");
        pruefe(s.wuerfeln(0) && !s.bewegen(0, 0) && s.bewegen(0, 1), "Start freimachen");

        // Bahn 0 bleibt nach zehn Schritten auf dem gegnerischen Start stehen.
        s = folge(new boolean[]{true,true,false,false}, 6, 6, 4, 6);
        zug(s, 0, 2);
        zug(s, 0, 2);
        zug(s, 0, 2);
        zug(s, 1, 1);
        pruefe(s.getFeld(0, 2) == 58 && s.getFeld(1, 1) == 10, "Schlagen beim Einsetzen");

        // Ohne weitere Hausfiguren darf dieselbe Figur wiederholt mit sechs ziehen.
        s = folge(allein, 6,6,6,1,6,2,6,3,6,6,6,6,6,6,6,6,1,2);
        int[] ausHaus = {0,0,1,1,2,2,3,3};
        for (int f : ausHaus) zug(s, 0, f);
        for (int i = 0; i < 6; i++) zug(s, 0, 0);
        pruefe(s.getFeld(0, 0) == 42, "Einzug ins eigene Ziel");
        pruefe(s.wuerfeln(0) && !s.bewegen(0, 0), "Zu hoch gewürfelt");
        pruefe(s.bewegen(0, 1), "Andere Figur bewegt sich");
        pruefe(s.getFeld(0, 1) == 7, "Überspringen auf der Laufbahn");
        zug(s, 0, 1);
        zug(s, 0, 0);
        pruefe(s.getFeld(0, 0) == 43, "Genauer Zieleinlauf");
        pruefe(s.wuerfeln(0) && !s.darfZiehen(0, 0), "Zielende bleibt belegt");

        s = folge(allein, 6,6,6,1,6,2,6,3,6,6,6,6,6,6,6,6,6,6,6,6,6);
        for (int f : ausHaus) zug(s, 0, f);
        for (int i = 0; i < 6; i++) zug(s, 0, 0);
        for (int i = 0; i < 6; i++) zug(s, 0, 1);
        pruefe(s.getFeld(0, 1) == 37 && s.wuerfeln(0) && !s.darfZiehen(0, 1),
                "Keine Figur im Ziel überspringen");

        Wuerfel w = new Wuerfel();
        for (int i = 0; i < 1000; i++) {
            int augen = w.wuerfeln();
            pruefe(augen >= 1 && augen <= 6, "Würfel außerhalb von 1 bis 6");
        }
        System.out.println("OK: Graph, Wurf, Auswahl, Zugwechsel, Schlagen und Zielregeln.");
    }
}