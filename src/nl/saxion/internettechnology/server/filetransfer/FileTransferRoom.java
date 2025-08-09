package nl.saxion.internettechnology.server.filetransfer;

import nl.saxion.internettechnology.server.filetransfer.models.WaitingRoom;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

public class FileTransferRoom implements Runnable {
    private final Socket senderSocket;
    private final Socket receiverSocket;

    public FileTransferRoom(WaitingRoom room) {
        this.senderSocket = room.getSender();
        this.receiverSocket = room.getReceiver();
    }

    @Override
    public void run() {
        try {
            InputStream inputStream = senderSocket.getInputStream();
            OutputStream outputStream = receiverSocket.getOutputStream();

            inputStream.transferTo(outputStream);
        } catch (IOException e) {
            System.err.println("Error during file transfer: " + e.getMessage());
        } finally {
            try {
                senderSocket.close();
                receiverSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing sockets: " + e.getMessage());
            }
        }
    }
}
