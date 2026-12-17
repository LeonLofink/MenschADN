package my_project.view;

import KAGO_framework.model.InteractiveGraphicalObject;
import my_project.control.ProgramController;
import my_project.model.Client1;
import my_project.model.Server1;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

/**
 * Bietet die vom KAGO-Framework vorgesehenen Methoden für Maus- und Tastaturereignisse an. Beide
 * Methoden sind derzeit leer. Die Eingaben am Spielbrett verarbeiten {@link BrettAnsicht} und
 * {@link ZugPanel} direkt über Swing.
 */
public class InputManager extends InteractiveGraphicalObject {

    private final ProgramController programController;

    /**
     * Speichert die Referenz auf die Spielsteuerung für die Ereignisverarbeitung.
     *
     * @param programController Steuerung der laufenden Anwendung
     */
    public InputManager(ProgramController programController){
        this.programController = programController;
    }

    /**
     * Wird beim Loslassen einer Maustaste aufgerufen und führt derzeit keine Spielaktion aus.
     *
     * @param e Mausereignis mit Position und Maustaste
     */
    @Override
    public void mouseReleased(MouseEvent e) {

    }

    /**
     * Nimmt einen Tastendruck entgegen. Aktuell ist keiner Taste eine Aktion zugeordnet.
     *
     * @param e Tastencode des Frameworks
     */
    @Override
    public void keyPressed(int e) {
    }

}
