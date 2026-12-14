package my_project.model;

import KAGO_framework.model.abitur.netz.Server;

public class Server1 extends Server {
    Spieler[] player = new Spieler[4];
    int currentPlayer = 0;
    int availablePlayers = 0;
    public Server1(int serverPort) {
        super(serverPort);
    }

    @Override
    public void processNewConnection(String pClientIP, int pClientPort) {
        System.out.println("New connection from " + pClientIP + ":" + pClientPort);
        if(availablePlayers < 4) {
            player[availablePlayers] = new Spieler(pClientIP, pClientPort);
            availablePlayers++;
        }
    }

    @Override
    public void processMessage(String pClientIP, int pClientPort, String pMessage) {
        my_project.model.ZugServer modul = zugServer;
        if (modul != null && modul.empfangen(pClientIP, pClientPort, pMessage)) return;
        System.out.println("Message from " + pClientIP + ":" + pClientPort + ": " + pMessage);

    }

    public void nextPlayer(){
        if(currentPlayer == availablePlayers){
            currentPlayer = 0;
        }else{
            currentPlayer++;
        }
    }

    @Override
    public void processClosingConnection(String pClientIP, int pClientPort) {
        my_project.model.ZugServer modul = zugServer;
        if (modul != null) modul.getrennt(pClientIP, pClientPort);
        System.out.println("Closing connection from " + pClientIP + ":" + pClientPort);
        for(int i = 0; i <= availablePlayers; i++) {
            if(player[i] != null && player[i].isPlayer(pClientIP, pClientPort)) {
                player[i] = null;
                for(int j = i; j < player.length-1; j++) {
                    player[j] = player[j + 1];
                } //Was???
                availablePlayers--;
            }
        }
    }
    private volatile my_project.model.ZugServer zugServer;

    public void setZugServer(my_project.model.ZugServer modul) {
        zugServer = modul;
        if (modul != null) modul.aktualisieren();
    }

}
