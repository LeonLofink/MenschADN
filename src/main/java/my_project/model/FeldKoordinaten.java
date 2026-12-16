package my_project.model;

/** Verbindet die Feldnummern des Graphen mit dem 1006 x 1000 PNG. */
public class FeldKoordinaten {
    public static final int BREITE = 1006;
    public static final int HOEHE = 1000;
    // Rasterwerte aus den gemessenen Feldmittelpunkten des PNG.
    private final int[] rasterX = {79,164,248,333,418,503,587,672,757,841,925};
    private final int[] rasterY = {76,160,245,330,414,499,584,668,753,838,922};
    private final int[][] raster = {
        // Laufbahn: Start links, dann im Uhrzeigersinn.
        {0,4},{1,4},{2,4},{3,4},{4,4},{4,3},{4,2},{4,1},{4,0},{5,0},
        {6,0},{6,1},{6,2},{6,3},{6,4},{7,4},{8,4},{9,4},{10,4},{10,5},
        {10,6},{9,6},{8,6},{7,6},{6,6},{6,7},{6,8},{6,9},{6,10},{5,10},
        {4,10},{4,9},{4,8},{4,7},{4,6},{3,6},{2,6},{1,6},{0,6},{0,5},
        // Zielreihen: jeweils von außen nach innen.
        {1,5},{2,5},{3,5},{4,5}, {5,1},{5,2},{5,3},{5,4},
        {9,5},{8,5},{7,5},{6,5}, {5,9},{5,8},{5,7},{5,6},
        // Häuser: links oben, rechts oben, rechts unten, links unten.
        {0,0},{1,0},{0,1},{1,1}, {9,0},{10,0},{9,1},{10,1},
        {9,9},{10,9},{9,10},{10,10}, {0,9},{1,9},{0,10},{1,10}
    };

    public int getX(int feld) { return rasterX[raster[feld][0]]; }
    public int getY(int feld) { return rasterY[raster[feld][1]]; }
}
