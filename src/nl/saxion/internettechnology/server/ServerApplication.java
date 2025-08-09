package nl.saxion.internettechnology.server;

import nl.saxion.internettechnology.server.filetransfer.FileTransferServer;
import nl.saxion.internettechnology.server.managers.ClientConnection;
import nl.saxion.internettechnology.server.managers.ClientsManager;
import nl.saxion.internettechnology.server.managers.models.Client;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerApplication {
    private static final int SERVER_PORT = 1337;
    public static final String SERVER_VERSION = "1.0.0";

    private ServerSocket serverSocket;

    public static void main(String[] args) { new ServerApplication().startServer();}

    private void startServer() {
        new Thread(new FileTransferServer(SERVER_PORT)).start();

        try {
            serverSocket = new ServerSocket(SERVER_PORT);
        } catch (IOException e) {
            throw new RuntimeException("Unable to start Server socket: " + e);
        }

        System.out.println("Chat server started on port " + SERVER_PORT);

        while (true) {
            // Wait for an incoming client-connection request (blocking).
            try {
                Socket socket = serverSocket.accept();

                Client client = new Client(socket);
                Thread clientConnection = new Thread(new ClientConnection(client, socket.getInputStream()));

                ClientsManager.getInstance().addClient(client);

                clientConnection.start();
            } catch (IOException e) {
                throw new RuntimeException("A connection occurred while establishing a connection to a new client: "+e);
            }
        }
    }
}