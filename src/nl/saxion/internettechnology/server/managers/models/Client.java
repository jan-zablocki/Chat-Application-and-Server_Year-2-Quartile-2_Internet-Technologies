package nl.saxion.internettechnology.server.managers.models;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;

public class Client {

    private String username;
    private final OutputStream outputStream;
    private final Socket socket;

    public Client(Socket socket) throws IOException {
        this.username = null;
        this.outputStream = socket.getOutputStream();
        this.socket = socket;
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    @Override
    public String toString() {
        return "Username: " + username;
    }

    public Socket getSocket() {
        return socket;
    }
}
