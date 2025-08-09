package nl.saxion.internettechnology.client.network;

import nl.saxion.internettechnology.shared.messages.StatusCode;
import nl.saxion.internettechnology.shared.messages.Username;

import java.io.*;
import java.util.Scanner;

import static nl.saxion.internettechnology.shared.JsonUtilities.fromJSON;
import static nl.saxion.internettechnology.shared.JsonUtilities.toJSON;
import static nl.saxion.internettechnology.shared.communications.Outgoing.sendString;

public class LoginHandler implements Runnable {
    private final InputStream inputStream;
    private final OutputStream outputStream;
    private final Scanner scanner;

    private boolean loggedIn = false;

    public LoginHandler(InputStream inputStream, OutputStream outputStream) {
        this.inputStream = inputStream;
        this.outputStream = outputStream;
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void run() {
        handleServerStream();
        while (!loggedIn) {
            System.out.print("Please Enter your username: ");
            String input = scanner.nextLine();
            Username username = new Username(input);

            sendString("ENTER " + toJSON(username), outputStream);
            handleServerStream();
        }
    }

    private void handleServerStream(){
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));

        try {
            String output = bufferedReader.readLine();
            if(output == null){
                System.out.println("Lost connection to server. Start the chat client again");
                System.exit(0);
            }
            String call = output.split(" ")[0];
            if (call.equals("ENTER_RESP")) {
                loginResponseHandler(output);
            } else if (call.equals("READY")){
                enterHandler();
            }else {
                System.out.println(output);
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void loginResponseHandler(String output){
        String json = output.split(" ", 2)[1];
        StatusCode statusCode = fromJSON(json, StatusCode.class);
        if(statusCode.getStatus().equalsIgnoreCase("ok")){
            System.out.println("Logged in!");
            System.out.println("Type \"/help\" to see all commands available");
            loggedIn = true;
        } else {
            errorLoginResponseHandler(statusCode);
        }
    }

    private void errorLoginResponseHandler(StatusCode statusCode){
        switch (statusCode.getCode()){
            case 5000:
                System.out.println("Error: User with this name already exists. Please try again.");
                break;
            case 5001:
                System.out.println("Error: Username has an invalid format or length. Please try again.");
                break;
            case 5002:
                System.out.println("Error: Already logged in. Finish your current session first.");
                break;
            default:
                System.out.println("Error: Unknown response from server. Please try again.");
                break;
        }
    }

    private void enterHandler(){
        System.out.println("Connected!");
    }
}
