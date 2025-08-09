package nl.saxion.internettechnology.server.filetransfer;

import nl.saxion.internettechnology.server.filetransfer.models.WaitingRoom;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.UUID;

public class FileTransferServer implements Runnable {
    private static final int CONNECTION_TIMEOUT_MS = 30000; //30 seconds in millis
    private final int serverPort;
    private final HashMap<UUID, WaitingRoom> rooms;

    public FileTransferServer(int serverPort) {
        this.serverPort = serverPort+1;
        this.rooms = new HashMap<>();
    }

    @Override
    public void run() {
        System.out.println("File transfer server started on port " + serverPort);

        try(ServerSocket serverSocket = new ServerSocket(serverPort)) {
            while (true) {
                Socket socket = serverSocket.accept();
                InputStream inputStream = socket.getInputStream();

                byte[] header = new byte[37];
                inputStream.read(header, 0, 37);
                String headerStr = new String(header).trim();

                UUID fileUUID = UUID.fromString(headerStr.substring(0, 36));
                char type = headerStr.charAt(36);

                synchronized (rooms) {
                    WaitingRoom room = rooms.get(fileUUID);

                    if (room == null) {
                        rooms.put(fileUUID, new WaitingRoom());
                        room = rooms.get(fileUUID);
                        new Thread(new TimeoutThread(fileUUID, room)).start();
                    }

                    assignPlace(room, type, socket);

                    if(room.isReady()){
                        new Thread(new FileTransferRoom(room)).start();
                        rooms.remove(fileUUID);
                    }
                }



            }
        } catch (IOException e) {
            throw new RuntimeException("A socket exception took place: " + e.getMessage());
        }
    }

    private void assignPlace(WaitingRoom room, char type, Socket socket) {
        switch (type) {
            case 'S' -> room.setSender(socket);
            case 'R' -> room.setReceiver(socket);
        }
    }

    private class TimeoutThread implements Runnable {
        private final UUID fileUUID;
        private final WaitingRoom room;

        public TimeoutThread(UUID fileUUID, WaitingRoom room) {
            this.fileUUID = fileUUID;
            this.room = room;
        }

        @Override
        public void run() {
            try {
                Thread.sleep(CONNECTION_TIMEOUT_MS); // 30 seconds timeout
                synchronized (rooms) {
                    if (!room.isReady()) {
                        if (room.getSender() != null) {
                            room.getSender().close();
                        }
                        if (room.getReceiver() != null) {
                            room.getReceiver().close();
                        }
                        rooms.remove(fileUUID);
                        System.out.println("Timeout: Room " + fileUUID + " removed due to inactivity.");
                    }
                }
            } catch (InterruptedException | IOException e) {
                System.err.println("TimeoutThread error: " + e.getMessage());
            }
        }
    }
}
