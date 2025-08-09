package nl.saxion.internettechnology.client.filetransfer;

import nl.saxion.internettechnology.shared.messages.FileTransferMessage;

import java.io.*;
import java.net.Socket;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import static nl.saxion.internettechnology.client.ClientApplication.SERVER_IP;
import static nl.saxion.internettechnology.client.ClientApplication.SERVER_PORT;

public class ReceiveFile implements Runnable {

    private final FileTransferMessage ftm;

    public ReceiveFile(FileTransferMessage message) {
        this.ftm = message;
    }

    @Override
    public void run() {
        System.out.println("File transfer from " + ftm.getSender() + " started");
            try  {
                Socket socket = new Socket(SERVER_IP, SERVER_PORT+1);
                InputStream inputStream = socket.getInputStream();

                String header = ftm.getUuid().toString() + "R";
                socket.getOutputStream().write(header.getBytes());

                try  {
                    FileOutputStream fileOutputStream = new FileOutputStream(ftm.getFilename());
                    inputStream.transferTo(fileOutputStream);
                    inputStream.close();

                    System.out.println("Validating file...");
                    if(isFileValid(ftm.getFilename(), ftm.getChecksum().toString())) {
                        System.out.println("File transfer to " + ftm.getRecipient() + " complete. Transfer complete successfully");
                    } else {
                        System.out.println("File validated. File is corrupted");
                    }

                } catch (IOException e) {
                    System.err.println("Error saving the file: " + e.getMessage());
                } finally {
                    inputStream.close();
                }

            } catch (IOException e) {
                System.err.println("File transfer failed: " + e.getMessage());
            }
    }

    // Generated using ChatGPT
    private boolean isFileValid(String filepath, String checksum) {
        Path path = new File(filepath).toPath();
        File file = new File(path.toString());
        if (!file.exists() || !file.isFile()) {
            return false;
        }

        try {
            MessageDigest md = MessageDigest.getInstance("MD5");

            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buffer = new byte[1024];
                int bytesRead;

                while ((bytesRead = fis.read(buffer)) != -1) {
                    md.update(buffer, 0, bytesRead);
                }
            }

            byte[] digest = md.digest();

            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                hexString.append(String.format("%02x", b));
            }

            return checksum.equalsIgnoreCase(hexString.toString());

        } catch (NoSuchAlgorithmException | IOException e) {
            return false;
        }
    }
}
