import KAGO_framework.Config;
import KAGO_framework.control.MainController;
import my_project.model.Client1;
import my_project.model.Server1;

public class MainProgram {

    /**
     * Die Main-Methode von Java startet das Programm. Sie ist einzigartig im ganzen Projekt.
     * Sie startet das Framework. Weitere Details zum Ablauf kann man sehen, wenn man mit STRG+Linksklick auf
     * "startFramework()" in der Methode klickt.
     *
     * Der gesamte Prozess endet mit dem Erzeugen eines Objekts der Klasse "ProgramController", die sich im Paket "my_project > control"
     * befindet. Dort sollte deine Arbeit beginnen.
     */
    public static void main (String[] args){
        Server1 server = new Server1(6666);
        System.out.println(server.isOpen() + "is open");
        Client1 client = new Client1("10.17.128.76", 6666);
        System.out.println(client.isConnected() + "is Connected");





        MainController.startFramework();

    }
}
