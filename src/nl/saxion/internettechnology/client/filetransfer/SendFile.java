package nl.saxion.internettechnology.client.filetransfer;

import nl.saxion.internettechnology.shared.messages.FileTransferMessage;

import java.io.FileInputStream;
import java.io.IOException;
import java.net.Socket;

import static nl.saxion.internettechnology.client.ClientApplication.SERVER_IP;
import static nl.saxion.internettechnology.client.ClientApplication.SERVER_PORT;

public class SendFile implements Runnable {
    private FileTransferMessage ftm;

    public SendFile(FileTransferMessage message) {
        this.ftm = message;
    }

    @Override
    public void run() {
        System.out.println("File transfer to " + ftm.getRecipient() + " started");
        try {
            Socket socket = new Socket(SERVER_IP, SERVER_PORT+1);
            FileInputStream fileInputStream = new FileInputStream(ftm.getFilename());

            byte[] header = (ftm.getUuid().toString() + "S").getBytes();
            socket.getOutputStream().write(header);

            fileInputStream.transferTo(socket.getOutputStream());

            fileInputStream.close();
            socket.close();

            System.out.println("File transfer to " + ftm.getRecipient() + " complete");
        } catch (IOException e) {
            System.err.println("File transfer failed: " + e.getMessage());
        }


    }
}
