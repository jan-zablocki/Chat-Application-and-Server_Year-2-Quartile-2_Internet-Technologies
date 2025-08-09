package nl.saxion.internettechnology.client.network.communications;

import nl.saxion.internettechnology.client.filetransfer.SendFile;
import nl.saxion.internettechnology.server.managers.ClientsManager;
import nl.saxion.internettechnology.shared.messages.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import static nl.saxion.internettechnology.client.ClientApplication.*;
import static nl.saxion.internettechnology.shared.JsonUtilities.*;

public class IncomingHandler implements Runnable {

    private final InputStream inputStream;
    private final Object pingMonitor;

    public IncomingHandler(InputStream inputStream, Object pingMonitor) {
        this.inputStream = inputStream;
        this.pingMonitor = pingMonitor;
    }

    @Override
    public void run() {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] command = line.split(" ",2);
                switch (command[0].split("_",2)[0]) {
                    case "PING":
                        pingHandler();
                        break;
                    case "ENTER":
                        enterHandler(command);
                        break;
                    case "JOINED":
                        joinHandler(command);
                        break;
                    case "BROADCAST":
                        broadcastHandler(command);
                        break;
                    case "HANGUP":
                        hangupHandler(command);
                        break;
                    case "PONG":
                        pongHandler(command);
                        break;
                    case "BYE":
                        byeHandler(command);
                        break;
                    case "LEFT":
                        leftHandler(command);
                        break;
                    case "PARSE":
                        parseHandler(command[0]);
                        break;
                    case "PRIVATE":
                        privateHandler(command);
                        break;
                    case "LIST":
                        listHandler(command);
                        break;
                    case "FILE":
                        fileTransferHandler(command);
                        break;
                    default:
                        unknownHandler();
                        break;
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void pongHandler(String[] args) {
        if (args[0].equals("PONG_ERROR")) {
            //Code code = new Code(args[1]);
            Code code = fromJSON(args[1], Code.class);
            if(code.getCode() == 8000){
                System.out.println("Error: Pong without ping");
            } else {
                unknownHandler();
            }
        } else {
            unknownHandler();
        }
    }

    private void parseHandler(String command) {
        if(command.equals("PARSE_ERROR")) {
            System.out.println("Error: Invalid message body. There was an error while parsing your message");
        } else {
            unknownHandler();
        }
    }

    private void byeHandler(String[] args) {
        if(args[0].equals("BYE_RESP")) {
            //I ignore status as the protocol defines only one. Add it here if more comes
            System.out.println("Successfully disconnected from the server");
        } else {
            unknownHandler();
        }
    }

    private void pingHandler(){
        synchronized (pingMonitor) {
            pingMonitor.notify();
        }
    }

    private void hangupHandler(String[] args){
        Code code = fromJSON(args[1], Code.class);
        if(code.getCode() == 7000){
            System.out.println("The server did not receive pong, thus the connection to server has ended. Closing application");
            System.exit(0);
        } else {
            unknownHandler();
        }
    }

    private void joinHandler(String[] args){
        Username username = fromJSON(args[1], Username.class);
        System.out.println(username + " has joined chat!");
    }

    private void enterHandler(String[] args){
        if(args[0].equals("ENTER_RESP")){
            Status status = fromJSON(args[1], Status.class);
            if(status.toString().equals("OK")){
                System.out.println("Successfully joined chat!");
            } else if(status.toString().equals("ERROR")){
                StatusCode statusCode = fromJSON(args[1], StatusCode.class);
                if(statusCode.getCode() == 5000){
                    System.out.println("Error: Username is already taken");
                } else if(statusCode.getCode() == 5001){
                    System.out.println("Error: Username has an invalid format or length");
                } else if(statusCode.getCode() == 5002){
                    System.out.println("Error: Already logged in");
                }
            } else {
                unknownHandler();
            }
        } else {
            unknownHandler();
        }
    }

    private void broadcastHandler(String[] args){
        if(args[0].equals("BROADCAST")){
            UserMessage userMessage = fromJSON(args[1], UserMessage.class);
            System.out.println(userMessage);
        } else if(args[0].equals("BROADCAST_RESP")){
            Status status = fromJSON(args[1], Status.class);
            if(status.toString().equals("ERROR")){
                StatusCode statusCode = fromJSON(args[1], StatusCode.class);
                if(statusCode.getCode() == 6000){
                    System.out.println("Error: User is not logged in");
                } else{
                    unknownHandler();
                }
            } else if (!status.toString().equals("OK")) {
                unknownHandler();
            }
        } else{
            unknownHandler();
        }
    }

    private void leftHandler(String[] args){
        Username username = fromJSON(args[1], Username.class);
        System.out.println(username + " has left chat!");
    }

    private void unknownHandler() {
        System.out.println("Your client sent an invalid command");
    }

    private void privateHandler(String[] command){
        String[] ending = command[0].split("_",2);
        if(ending.length > 1 && ending[1].equals("RES")){
            statusCodeHandler(command[1]);
        } else {
            if(isValidJSON(command[1], UserMessage.class)) {
                UserMessage userMessage = fromJSON(command[1], UserMessage.class);
                System.out.println(userMessage.getUsername() + " -> you: " + userMessage.getMessage());
            }
        }
    }

    private void listHandler(String[] command){
        String[] ending = command[0].split("_",2);
        if(ending.length > 1 && ending[1].equals("RES")){
            statusCodeHandler(command[1]);
        } else {
            String[] users = fromJSON(command[1], Usernames.class).getUsernames();
            System.out.println("List of users: ");
            for(String user : users){
                System.out.println("\t * " + user);
            }
        }
    }

    private void statusCodeHandler(String json){
        if(isValidJSON(json, StatusCode.class)){
            StatusCode statusCode = fromJSON(json, StatusCode.class);
            if(statusCode.getStatus().equals("ERROR")){
                int code = statusCode.getCode();
                if(code == 6000){
                    System.out.println("Error: User is not logged in");
                } else if(code == 6001){
                    System.out.println("Error: Requested user not found");
                }
            }
        }
    }

    private void fileTransferHandler(String[] command){
        String[] ending = command[0].split("_",2);
        if(ending.length > 1 && ending[1].equals("REQ")){
            if(isValidJSON(command[1], FileTransferMessage.class)) {
                FileTransferMessage ftm = fromJSON(command[1], FileTransferMessage.class);
                String username = ftm.getSender();
                if (getFileTransferMessage() == null) {
                    String filename = ftm.getFilename();
                    String size = ftm.getSize();
                    setFileTransferMessage(ftm);
                    setFileTransferStatus('r');
                    System.out.println(username + " wants to transfer " + filename + " (" + size + ")");
                    System.out.println("To accept type '/file accept' or to reject '/file reject'");
                } else if (getFileTransferThread().isAlive()){
                    StatusCode statusCode = new StatusCode("ERROR", 10000);
                    String output = "FILE_RES " + toJSON(statusCode);
                    ClientsManager.getInstance().sendPrivateMessage(output, username);
                }else {
                    System.out.println("A request to transfer the file automatically rejected, as there is a pending request already.");
                    System.out.println("Accept or reject the request to remove pending file transfers");
                    StatusCode statusCode = new StatusCode("ERROR", 10000);
                    String output = "FILE_RES " + toJSON(statusCode);
                    ClientsManager.getInstance().sendPrivateMessage(output, username);
                }
            }
        } else if (ending.length > 1 && ending[1].equals("RES")){
            if(isValidJSON(command[1], Status.class)){
                setFileTransferThread(new Thread(new SendFile(getFileTransferMessage())));
                getFileTransferThread().start();
                setFileTransferMessage(null);
                setFileTransferStatus('n');
            }
            if (isValidJSON(command[1], StatusCode.class)) {
                statusCodeHandler(command[1]);
            }
        }
    }
}
