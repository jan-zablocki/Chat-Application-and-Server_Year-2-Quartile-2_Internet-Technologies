package nl.saxion.internettechnology.client.network.communications;

import nl.saxion.internettechnology.client.network.PingPongHandler;
import nl.saxion.internettechnology.client.filetransfer.ReceiveFile;
import nl.saxion.internettechnology.shared.messages.*;

import java.io.File;
import java.io.OutputStream;
import java.util.Scanner;

import static nl.saxion.internettechnology.client.ClientApplication.*;
import static nl.saxion.internettechnology.client.creator.CreateFileTransferRequest.createFileTransferMessageRequest;
import static nl.saxion.internettechnology.shared.JsonUtilities.toJSON;

import static nl.saxion.internettechnology.shared.communications.Outgoing.sendString;

public class OutgoingHandler implements Runnable {
    private final Object pingMonitor;

    private final OutputStream outputStream;
    private final Scanner scanner;


    public OutgoingHandler(OutputStream outputStream, Object pingMonitor) {
        this.outputStream = outputStream;
        this.pingMonitor = pingMonitor;
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void run() {
        Thread pingPongThread = new Thread(new PingPongHandler(outputStream, pingMonitor));
        pingPongThread.start();

        String input;
        while (true) {
            input = scanner.nextLine();
            if(!input.isEmpty()) {
                String firstWord = input.split(" ")[0];
                if(firstWord.charAt(0) == '/'){
                    switch (input.split(" ")[0]) {
                        case "/logout":
                            logout();
                            break;
                        case "/help":
                            help();
                            break;
                        case "/private":
                            privateMessage(input);
                            break;
                        case "/list":
                            list();
                            break;
                        case "/file":
                            file(input);
                            break;
                        default:
                            System.out.println("Unknown command");
                            break;
                    }
                } else {
                    sendMessage(input);
                }
            } else {
                sendMessage("");
            }

        }
    }

    private void help(){
        System.out.println("""
                        List of commands available:\s
                        \t * /help - Help menu with all of the available commands
                        \t * /logout - Logout of the chat and exit the application
                        \t * /private <username> <message> - Private chat messages
                        \t * /list - List all users online
                        \t * /file transfer <username> <filepath> - Request file transfer
                        \t * /file accept - Accept file transfer
                        \t * /file reject - Reject file transfer
                        """
                );
    }

    private void sendMessage(String message) {
        Message messageObject = new Message(message);
        sendString("BROADCAST_REQ " + toJSON(messageObject), outputStream);
    }

    private void logout(){
        sendString("BYE", outputStream);
        System.exit(0);
    }

    private void privateMessage(String input){
        String[] inputParts = input.split(" ", 3);
        if(inputParts.length == 3){
            UserMessage userMessage = new UserMessage(inputParts[1], inputParts[2]);
            String output = "PRIVATE_REQ " + toJSON(userMessage);
            sendString(output, outputStream);
        } else {
            System.out.println("Not enough arguments. Look for command use under /help");
        }
    }

    private void list(){
        sendString("LIST", outputStream);
    }

    private void file(String input){
        if(getFileTransferThread() == null || !getFileTransferThread().isAlive()){
            String[] inputParts = input.split(" ", 3);
            switch (inputParts[1]) {
                case "transfer" -> makeFileTransferRequest(input);
                case "accept" -> startFileTransfer();
                case "reject" -> rejectFileTransfer();
            }
        } else {
            System.out.println("There is an active file transfer taking place. Wait till the file transfer is over");
        }
    }

    private void startFileTransfer(){
        if (getFileTransferMessage() != null) {

            if(getFileTransferStatus() == 'r'){

                String directory = getValidDirectory() + getFileTransferMessage().getFilename();

                getFileTransferMessage().setFilename(directory);

                Status status = new Status("OK", getFileTransferMessage().getSender());
                String output = "FILE_RES " + toJSON(status);
                sendString(output, outputStream);

                setFileTransferThread(new Thread(new ReceiveFile(getFileTransferMessage())));
                getFileTransferThread().start();


                //Send information to the sender to start its thread
                setFileTransferMessage(null);
                setFileTransferStatus('n');

            } else {
                System.out.println("Invalid file transfer status. Please try again");
            }

        } else {
            System.out.println("There is no file transfer pending that can be accepted");
        }
    }

    private void rejectFileTransfer(){
        if (getFileTransferMessage() != null) {
            String username = getFileTransferMessage().getRecipient();
            StatusCode statusCode = new StatusCode("ERROR", 10000);
            String output = "FILE_RES " + toJSON(statusCode);
            sendString(output, outputStream);
            setFileTransferMessage(null);
            setFileTransferStatus('n');
            System.out.println("File transfer rejected");
        } else {
            System.out.println("There is no file transfer pending that can be rejected");
        }
    }

    private void makeFileTransferRequest(String input){
        String[] inputParts =  input.split(" ", 4);
        FileTransferMessage ftm = createFileTransferMessageRequest(null, inputParts[2], inputParts[3]);
        if(ftm != null){
            String output = "FILE_REQ " + toJSON(ftm);
            sendString(output, outputStream);
            setFileTransferStatus('s');
            setFileTransferMessage(ftm);
            System.out.println("File transfer request was sent to " + ftm.getRecipient());
        } else {
            System.out.println("Unable to create file transfer request. Check if file path is correct");
        }
    }

    public String getValidDirectory() {
        String directoryPath;
        String separator = File.separator;

        while (true) {
            System.out.print("Enter path of where you want to save the file: ");
            directoryPath = scanner.nextLine();
            File dir = new File(directoryPath);

            if (dir.exists() && dir.isDirectory()) {
                if (!directoryPath.endsWith(separator)) {
                    directoryPath += separator;
                }
                break;
            } else {
                System.out.println("Invalid directory. Please try again.");
            }
        }
        return directoryPath;
    }

}