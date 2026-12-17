package my_project.model;

import KAGO_framework.model.GraphicalObject;
import KAGO_framework.view.DrawTool;
import my_project.Config;

import java.awt.*;

/**
 * Lädt das Hintergrundbild für ein grafisches Objekt des KAGO-Frameworks. Im Swing-Spielfenster
 * übernimmt {@link my_project.view.BrettAnsicht} die Darstellung der Felder und Figuren.
 */
public class GameBoard extends GraphicalObject {

    /**
     * Versucht, die in {@link Config#BACKGROUND_PATH} angegebene Datei als Bild des KAGO-Objekts
     * zu laden.
     */
    public GameBoard(){
        setNewImage(Config.BACKGROUND_PATH);

    }

    /**
     * Setzt die aktuelle Zeichenfarbe des KAGO-Zeichenwerkzeugs auf Dunkelblau. Der Methodenrumpf
     * zeichnet selbst kein Bild.
     *
     * @param drawTool vom Framework bereitgestelltes Zeichenwerkzeug
     */
    @Override
    public void draw(DrawTool drawTool) {
        drawTool.setCurrentColor(new Color(24, 52, 84));
    }

    /**
     * Wird vom Framework für zeitabhängige Änderungen aufgerufen. Das Hintergrundobjekt bleibt
     * unverändert.
     *
     * @param dt vergangene Zeit seit der letzten Aktualisierung in Sekunden
     */
    @Override
    public void update(double dt){

    }

}
