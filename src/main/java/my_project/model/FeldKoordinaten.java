package my_project.model;

import my_project.view.FeldGraph;

/**
 * Ordnet jeder der 72 Feldnummern aus {@link FeldGraph} den Mittelpunkt im 1006 ×
 * 1000 Pixel großen Brettbild zu. Jeder Eintrag in {@code raster} enthält eine Spalte und eine
 * Zeile. Erst der Zugriff auf {@code rasterX} und {@code rasterY} liefert Pixelkoordinaten.
 *
 * <p>Feld 0 hat das Rasterpaar {@code (0, 4)}. Sein Mittelpunkt liegt im Originalbild bei
 * {@code (79, 414)}. Die Anpassung an die Fenstergröße übernimmt die Brettansicht.</p>
 */
public class FeldKoordinaten {
    /** Breite des Originalbildes in Pixeln vor der Skalierung. */
    public static final int BREITE = 1006;
    /** Höhe des Originalbildes in Pixeln vor der Skalierung. */
    public static final int HOEHE = 1000;
    // Rasterwerte aus den gemessenen Feldmittelpunkten des PNG
    private final int[] rasterX = {79,164,248,333,418,503,587,672,757,841,925};
    private final int[] rasterY = {76,160,245,330,414,499,584,668,753,838,922};
    private final int[][] raster = {
        // Laufbahn: Start links, dann im Uhrzeigersinn
        {0,4},{1,4},{2,4},{3,4},{4,4},{4,3},{4,2},{4,1},{4,0},{5,0},
        {6,0},{6,1},{6,2},{6,3},{6,4},{7,4},{8,4},{9,4},{10,4},{10,5},
        {10,6},{9,6},{8,6},{7,6},{6,6},{6,7},{6,8},{6,9},{6,10},{5,10},
        {4,10},{4,9},{4,8},{4,7},{4,6},{3,6},{2,6},{1,6},{0,6},{0,5},
        // Zielreihen: jeweils von außen nach innen
        {1,5},{2,5},{3,5},{4,5}, {5,1},{5,2},{5,3},{5,4},
        {9,5},{8,5},{7,5},{6,5}, {5,9},{5,8},{5,7},{5,6},
        // Häuser: links oben, rechts oben, rechts unten, links unten
        {0,0},{1,0},{0,1},{1,1}, {9,0},{10,0},{9,1},{10,1},
        {9,9},{10,9},{9,10},{10,10}, {0,9},{1,9},{0,10},{1,10}
    };

    /**
     * Schlägt die Spalte des Feldes im horizontalen Raster nach.
     *
     * @param feld Feldnummer von 0 bis 71
     * @return Abstand des Feldmittelpunkts vom linken Bildrand in Pixeln
     * @throws ArrayIndexOutOfBoundsException wenn die Feldnummer außerhalb des Rasters liegt
     */
    public int getX(int feld) { return rasterX[raster[feld][0]]; }

    /**
     * Schlägt die Zeile des Feldes im vertikalen Raster nach.
     *
     * @param feld Feldnummer von 0 bis 71
     * @return Abstand des Feldmittelpunkts vom oberen Bildrand in Pixeln
     * @throws ArrayIndexOutOfBoundsException wenn die Feldnummer außerhalb des Rasters liegt
     */
    public int getY(int feld) { return rasterY[raster[feld][1]]; }
}
