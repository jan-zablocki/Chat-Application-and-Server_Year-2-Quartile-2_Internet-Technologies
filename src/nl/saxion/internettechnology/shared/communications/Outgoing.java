package nl.saxion.internettechnology.shared.communications;

import nl.saxion.internettechnology.shared.messages.Code;
import nl.saxion.internettechnology.shared.messages.Status;
import nl.saxion.internettechnology.shared.messages.StatusCode;

import java.io.OutputStream;
import java.io.PrintWriter;

import static nl.saxion.internettechnology.shared.JsonUtilities.toJSON;

public class Outgoing {
    public static void sendString(String string, OutputStream outputStream) {
        PrintWriter writer = new PrintWriter(outputStream);
        writer.println(string);
        writer.flush();     // The flush method sends the messages from the output buffer to client.
    }

    public static void sendErrorCodeMessage(String message, int errorCode, OutputStream outputStream) {
        StatusCode statusCode = new StatusCode("ERROR", errorCode);
        sendString(message + " " + toJSON(statusCode) , outputStream);
    }

    public static void sendErrorCode(String message, int errorCode, OutputStream outputStream) {
        Code code = new Code(errorCode);
        sendString(message + " " + toJSON(code) , outputStream);
    }

    public static void sendOkStatus(String type, OutputStream outputStream) {
        Status status = new Status("OK");
        String response = type + " " + toJSON(status);
        sendString(response, outputStream);
    }
}
