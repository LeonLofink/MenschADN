package my_project.model;

import KAGO_framework.model.abitur.netz.Server;

public class Server1 extends Server {
    public Server1(int serverPort) {
        super(serverPort);
    }

    @Override
    public void processNewConnection(String pClientIP, int pClientPort) {
        System.out.println("New connection from " + pClientIP + ":" + pClientPort);
    }

    @Override
    public void processMessage(String pClientIP, int pClientPort, String pMessage) {
        System.out.println("Message from " + pClientIP + ":" + pClientPort + ": " + pMessage);
    }

    @Override
    public void processClosingConnection(String pClientIP, int pClientPort) {
        System.out.println("Closing connection from " + pClientIP + ":" + pClientPort);
    }

}
