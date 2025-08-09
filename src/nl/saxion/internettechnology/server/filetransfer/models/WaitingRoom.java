package nl.saxion.internettechnology.server.filetransfer.models;

import java.net.Socket;

public class WaitingRoom {
    private Socket sender;
    private Socket receiver;

    public void setSender(Socket sender) {
        this.sender = sender;
    }

    public void setReceiver(Socket receiver) {
        this.receiver = receiver;
    }

    public Socket getSender() {
        return sender;
    }

    public Socket getReceiver() {
        return receiver;
    }

    public boolean isReady(){
        return sender != null && receiver != null;
    }

}
