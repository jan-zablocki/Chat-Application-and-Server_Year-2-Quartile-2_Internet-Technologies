package nl.saxion.internettechnology.client;

import nl.saxion.internettechnology.client.network.communications.IncomingHandler;
import nl.saxion.internettechnology.client.network.LoginHandler;
import nl.saxion.internettechnology.client.network.communications.OutgoingHandler;
import nl.saxion.internettechnology.shared.messages.FileTransferMessage;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Scanner;

/*
* Code based of ChatGPT prompts. The code below is not a copy past of the response but a thoughtful and understanding use of the response.
* The link to the conversation can be found in the link below
* https://chatgpt.com/share/6736a5a8-0410-8006-b16a-78926c52e246
*/

//TODO: Convert to singleton
public class ClientApplication {
    private final int TIMEOUT = 2500;

    public static String SERVER_IP = "127.0.0.1";
    public static int SERVER_PORT = 1337;
    private Scanner scanner;
    private static FileTransferMessage fileTransferMessage = null;
    private static char fileTransferStatus = 'n';
    private static Thread fileTransferThread;

    public static void main(String[] args) {
        new ClientApplication().connectToServer();
    }

    private void connectToServer(){
        System.out.println("Connecting to " + SERVER_IP + ":" + SERVER_PORT + "...");
        Object pingMonitor = new Object();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT);

            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket.getOutputStream();

            Thread loginThread = new Thread(new LoginHandler(inputStream, outputStream));
            loginThread.start();
            loginThread.join();

            Thread inputThread = new Thread(new IncomingHandler(inputStream, pingMonitor));
            Thread outputThread =  new Thread(new OutgoingHandler(outputStream, pingMonitor));

            inputThread.start();
            outputThread.start();

            outputThread.join();
            inputThread.join();

        } catch (IOException e) {
            changeServer();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void changeServer(){
        scanner = new Scanner(System.in);
        System.out.print("Unable to connect to server. Do you want to try to connect to a different one [y/n]: ");
        String input = scanner.nextLine();
        if (input.equalsIgnoreCase("y")) {
            System.out.print("IP address to connect to: ");
            SERVER_IP = scanner.nextLine(); //TODO: Input Validation
            System.out.print("Port to connect to: ");
            SERVER_PORT = scanner.nextInt(); //TODO: Input Validation
            connectToServer();
        } else if (!input.equalsIgnoreCase("n")){
            changeServer();
        } else {
            System.out.println("Quitting...");
        }

    }

    public static FileTransferMessage getFileTransferMessage() {
        return fileTransferMessage;
    }

    public static void setFileTransferMessage(FileTransferMessage fileTransferMessage) {
        ClientApplication.fileTransferMessage = fileTransferMessage;
    }

    public static char getFileTransferStatus() {
        return fileTransferStatus;
    }

    public static void setFileTransferStatus(char fileTransferStatus) {
        ClientApplication.fileTransferStatus = fileTransferStatus;
    }

    public static Thread getFileTransferThread(){
        return fileTransferThread;
    }

    public static void setFileTransferThread(Thread fileTransferThread){
        ClientApplication.fileTransferThread = fileTransferThread;
    }

}