package nl.saxion.internettechnology.client.network;

import java.io.OutputStream;
import static nl.saxion.internettechnology.shared.communications.Outgoing.sendString;

public class PingPongHandler implements Runnable {

    private final OutputStream outputStream;
    private final Object pingMonitor;

    public PingPongHandler(OutputStream outputStream, Object pingMonitor) {
        this.outputStream = outputStream;
        this.pingMonitor = pingMonitor;
    }

    @Override
    public void run() {
        while (true) {
            try {
                synchronized (pingMonitor) {
                    pingMonitor.wait();
                }
                sendString("PONG", outputStream);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

        }
    }
}
