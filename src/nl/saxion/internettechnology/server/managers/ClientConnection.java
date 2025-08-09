package nl.saxion.internettechnology.server.managers;

import nl.saxion.internettechnology.server.managers.models.Client;
import nl.saxion.internettechnology.server.network.LoginHandler;
import nl.saxion.internettechnology.server.network.PingPongHandler;
import nl.saxion.internettechnology.shared.messages.*;

import java.io.*;
import java.nio.file.Path;
import java.util.UUID;

import static nl.saxion.internettechnology.shared.JsonUtilities.*;
import static nl.saxion.internettechnology.shared.communications.Outgoing.sendErrorCodeMessage;
import static nl.saxion.internettechnology.shared.communications.Outgoing.sendOkStatus;
import static nl.saxion.internettechnology.shared.communications.Outgoing.sendString;

public class ClientConnection implements Runnable {
    private final Client client;
    private final InputStream inputStream;
    private boolean exitedNormally = false;

    public ClientConnection(Client client, InputStream inputStream) {
        this.client = client;
        this.inputStream = inputStream;
    }

    @Override
    public void run() {
        try {
            Thread loginThread = new Thread(new LoginHandler(inputStream, client));
            loginThread.start();
            loginThread.join();

            PingPongHandler pingPongHandler = new PingPongHandler(client);
            new Thread(pingPongHandler).start();

            if(client.getUsername() != null){
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                String line;

                loop: while ((line = reader.readLine()) != null) {
                    String[] command = line.split(" ",2);
                    switch (command[0].split("_",2)[0]) {
                        case "BROADCAST":
                            broadcastHandler(command);
                            break;
                        case "PONG":
                            pingPongHandler.receivedPong();
                            break;
                        case "BYE":
                            exitedNormally = true;
                            break loop;
                        case "FILE":
                            fileTransferHandler(command);
                            break;
                        case "PRIVATE":
                            privateMessageHandler(command[1]);
                            break;
                        case "LIST":
                            listHandler();
                            break;
                        default:
                            unknownHandler();
                            break;
                    }
                }
            }



        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } catch (IOException ignored) {
        } finally {
            try {
                byeHandler();
            } catch (IOException e) {
                System.err.println("An error has occurred while ending connection: " + e.getMessage());
                throw new RuntimeException(e);
            }
        }
    }

    private void byeHandler() throws IOException {

        sendOkStatus("BYE_RESP", client.getOutputStream());

        if(client.getUsername() != null){
            String leftMessage = "LEFT " + toJSON(new Username(client.getUsername()));
            ClientsManager.getInstance().sendMessage(leftMessage, client.getUsername());

            if(exitedNormally){
                System.out.println(client.getUsername() + " has left the server");

            } else {
                System.out.println(client.getUsername() + " got disconnected");
            }
        }

        client.getSocket().close();
        ClientsManager.getInstance().removeClient(client);

    }

    private void broadcastHandler(String[] command) {
        if(command[0].equals("BROADCAST_REQ")){
            if(isValidJSON(command[1], Message.class)){
                Message message = fromJSON(command[1], Message.class);
                UserMessage userMessage = new UserMessage(client.getUsername(), message.toString());
                System.out.println(userMessage.getUsername() + ": " + userMessage.getMessage());
                ClientsManager.getInstance().sendMessage("BROADCAST " + toJSON(userMessage), client.getUsername());
                sendOkStatus("BROADCAST_RESP", client.getOutputStream());
            } else {
                System.out.println("Error parsing in Broadcast");
                parseErrorHandler();
            }
        } else {
            unknownHandler();
        }
    }

    private void unknownHandler() {
        sendString("UNKNOWN_COMMAND", client.getOutputStream());
    }

    private void parseErrorHandler(){
        sendString("PARSE_ERROR", client.getOutputStream());
    }

    //Private message handler by default assume that PRIVATE call has only one kind of extension
    private void privateMessageHandler(String command) {
        if(isValidJSON(command, UserMessage.class)){
            UserMessage userMessageFromSender = fromJSON(command, UserMessage.class);
            UserMessage userMessageToRecipient = new UserMessage(client.getUsername(), userMessageFromSender.getMessage());
            String jsonMessage = "PRIVATE " + toJSON(userMessageToRecipient);
            if(!ClientsManager.getInstance().sendPrivateMessage(jsonMessage, userMessageFromSender.getUsername())){
                sendErrorCodeMessage("PRIVATE_RESP", 6001, client.getOutputStream());
            } else {
                System.out.println(client.getUsername() + " sent a private message to " + userMessageFromSender.getUsername());
            }
        } else {
            parseErrorHandler();
        }
    }

    private void listHandler() {
        String[] usernamesStringArray = ClientsManager.getInstance().getUsernames();
        Usernames usernamesObject = new Usernames(usernamesStringArray);
        String output = "LIST " + toJSON(usernamesObject);
        sendString(output, client.getOutputStream());
    }

    private void fileTransferHandler(String[] command) {
        String[] ending = command[0].split("_",2);
        if(ending.length > 1){
            if(ending[1].equals("REQ")){
                if(isValidJSON(command[1], FileTransferMessage.class)){
                    FileTransferMessage fileTransferMessageFromSender = fromJSON(command[1], FileTransferMessage.class);
                    String username = fileTransferMessageFromSender.getRecipient();
                    if(username.equals(client.getUsername())){
                        String size = fileTransferMessageFromSender.getSize();
                        String checksum = fileTransferMessageFromSender.getChecksum();
                        UUID uuid = fileTransferMessageFromSender.getUuid();


                        Path path = new File(fileTransferMessageFromSender.getFilename()).toPath();
                        String filename = path.getFileName().toString();


                        FileTransferMessage fileTransferMessageToRecipient = new FileTransferMessage(username, client.getUsername(), filename, size, checksum, uuid);
                        String jsonMessage = "FILE_REQ " + toJSON(fileTransferMessageToRecipient);
                        if(!ClientsManager.getInstance().sendPrivateMessage(jsonMessage, username)){
                            sendErrorCodeMessage("FILE_RES", 6001, client.getOutputStream());
                        } else {
                            System.out.println( client.getUsername() + " made a file transfer request message to " + fileTransferMessageFromSender.getRecipient());
                        }
                    }
                } else {
                    System.out.println("Error parsing in request");
                    parseErrorHandler();
                }
            } else if(ending[1].equals("RES")){
                if(isValidJSON(command[1], Status.class)){
                    Status status = fromJSON(command[1], Status.class);
                    String username = status.getUsername();
                    Status newStatus = new Status(status.getStatus());
                    String message = "FILE_RES " + toJSON(newStatus);
                    ClientsManager.getInstance().sendPrivateMessage(message, username);

                }else if(isValidJSON(command[1], StatusCode.class)){
                    StatusCode statusCode = fromJSON(command[1], StatusCode.class);
                    String username = statusCode.getUsername();
                    StatusCode newStatusCode = new StatusCode(statusCode.getStatus(), statusCode.getCode());
                    String output = "FILE_RES " + toJSON(newStatusCode);
                    ClientsManager.getInstance().sendPrivateMessage(output, username);
                } else {
                    parseErrorHandler();
                }
            } else {
                unknownHandler();
            }
        } else {
            unknownHandler();
        }
    }
}
