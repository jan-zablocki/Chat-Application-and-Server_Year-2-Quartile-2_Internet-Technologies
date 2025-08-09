package nl.saxion.internettechnology.client.creator;

import nl.saxion.internettechnology.shared.messages.FileTransferMessage;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Scanner;
import java.util.UUID;

public class CreateFileTransferRequest {


    public static FileTransferMessage createFileTransferMessageRequest(String sender, String recipient, String filePath) {
        Path path = new File(filePath).toPath();

        File file = new File(path.toString());
        if (!file.exists() || !file.isFile()) {
            return null;
        }

        try {
            String filename = file.getAbsolutePath();
            String size = formatFileSize(file.length());
            System.out.println("Calculating checksum...");
            String checksum = calculateMD5Checksum(file);
            UUID uuid = UUID.randomUUID();

            return new FileTransferMessage(recipient, sender, filename, size, checksum, uuid);

        } catch (IOException | NoSuchAlgorithmException e) {
            System.err.println("Error processing file while generating file transfer request: " + e.getMessage());
        }
        return null;

    }

    //Generated using ChatGPT
    private static String formatFileSize(long sizeInBytes) {
        double size = sizeInBytes;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = 0;

        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }

        return String.format("%.1f %s", size, units[unitIndex]);
    }

    //Generated using ChatGPT
    private static String calculateMD5Checksum(File file) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("MD5");
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                md.update(buffer, 0, bytesRead);
            }
        }

        byte[] digest = md.digest();
        BigInteger bigInt = new BigInteger(1, digest);
        return String.format("%032x", bigInt);
    }
}
