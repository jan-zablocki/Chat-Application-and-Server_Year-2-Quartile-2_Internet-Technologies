package nl.saxion.internettechnology.server.network;
import nl.saxion.internettechnology.server.managers.models.Client;

import java.io.IOException;
import java.io.OutputStream;

import static nl.saxion.internettechnology.shared.communications.Outgoing.*;

public class PingPongHandler implements Runnable {
    private final Client client;
    private final OutputStream outputStream;
    private boolean awaitingPong = false;
    private final Object lock = new Object();
    private static final int PING_INTERVAL = 10000; // 5 seconds
    private static final int PONG_TIMEOUT = 3000;

    public PingPongHandler(Client client) {
        this.client = client;
        this.outputStream = client.getOutputStream();
    }

    @Override
    public void run() {
        try {
            Thread.sleep(PING_INTERVAL);
            while (client.getSocket().isConnected()) {
                synchronized (lock) {
                    sendString("PING", outputStream);
                    awaitingPong = true;

                    // Wait for PONG response within timeout
                    lock.wait(PONG_TIMEOUT);

                    if (awaitingPong) { // If still true, PONG was not received in time
                        disconnectClient();
                        break;
                    }
                }

                // Wait before sending the next PING
                Thread.sleep(PING_INTERVAL);
            }
        } catch (InterruptedException e) {
            System.err.println("PingPongHandler interrupted for client " + client.getUsername());
            Thread.currentThread().interrupt();
        }
    }

    public void receivedPong() {
        if (awaitingPong) {
            synchronized (lock) {
                awaitingPong = false;
                lock.notify();
            }
        } else {
            sendErrorCode("PONG_ERROR", 8000, outputStream);
        }
    }

    private void disconnectClient() {
        try {
            sendErrorCode("HANGUP", 7000, outputStream);
            client.getSocket().close();
        } catch (IOException e) {
            System.err.println("An error has occurred while ending connection: " + e.getMessage());
        }

    }
}
