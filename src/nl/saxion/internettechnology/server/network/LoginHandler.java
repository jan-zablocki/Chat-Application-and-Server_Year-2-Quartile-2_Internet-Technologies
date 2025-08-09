package nl.saxion.internettechnology.server.network;

import nl.saxion.internettechnology.server.managers.ClientsManager;
import nl.saxion.internettechnology.server.managers.models.Client;
import nl.saxion.internettechnology.shared.messages.Version;
import nl.saxion.internettechnology.shared.messages.Status;
import nl.saxion.internettechnology.shared.messages.Username;

import java.io.*;

import static nl.saxion.internettechnology.server.ServerApplication.SERVER_VERSION;
import static nl.saxion.internettechnology.shared.JsonUtilities.*;
import static nl.saxion.internettechnology.shared.communications.Outgoing.*;

public class LoginHandler implements Runnable {
    private final InputStream inputStream;
    private final OutputStream outputStream;
    private final Client client;

    public LoginHandler(InputStream inputStream, Client client) {
        this.inputStream = inputStream;
        this.outputStream = client.getOutputStream();
        this.client = client;
    }
    @Override
    public void run() {
        Version version = new Version(SERVER_VERSION);
        sendString("READY " + toJSON(version), outputStream);
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] command = line.split(" ",2);
                if (command[0].split("_", 2)[0].equals("ENTER")) {
                    if(isValidJSON(command[1], Username.class)) {
                            String username = fromJSON(command[1], Username.class).toString();
                            if(!isValidUsername(username)) {
                                sendErrorCodeMessage("ENTER_RESP", 5001,outputStream);
                            } else if (!isUsernameFree(username)) {
                                sendErrorCodeMessage("ENTER_RESP", 5000, outputStream);
                            } else {
                                successfulLoginHandler(username);
                                break;
                            }
                    } else {
                        sendString("PARSE_ERROR", outputStream);
                    }
                } else if(command[0].split("_", 2)[0].equals("PONG")) {
                    sendErrorCode("PONG_ERROR", 8000, outputStream);
                } else {
                    //I assume that default behavior that when not logged in, any commend returns that user is not logged in error
                    //This is a decision to avoid unlogged user to probe the server for working and not working commands
                    String output = command[0];

                    if (output.endsWith("_REQ")) {
                        output = output.substring(0, output.length() - 4);
                    }

                    sendErrorCodeMessage( output + "_RESP", 6000, outputStream);
                }
            }
        } catch (IOException e) {
            ClientsManager.getInstance().removeClient(client);
            //System.err.println("While logging in, an InputStream occurred and null was output");
        }
    }

    private static boolean isValidUsername(String username) {
        String regex = "^[a-zA-Z0-9_]{3,14}$";
        return username != null && username.matches(regex);
    }

    private static boolean isUsernameFree(String username) {
        return ClientsManager.getInstance().isUsernameFree(username);
    }


    private void successfulLoginHandler(String username){
        client.setUsername(username);
        System.out.println(username + " has logged in!");

        Status status = new Status("OK");
        sendString("ENTER_RESP " + toJSON(status), outputStream);

        String message = "JOINED " + toJSON(new Username(username));
        ClientsManager.getInstance().sendMessage(message,username);
    }
}
