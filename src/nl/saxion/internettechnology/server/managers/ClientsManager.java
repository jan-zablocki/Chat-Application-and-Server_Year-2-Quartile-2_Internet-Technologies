package nl.saxion.internettechnology.server.managers;

import nl.saxion.internettechnology.server.managers.models.Client;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static nl.saxion.internettechnology.shared.communications.Outgoing.sendString;

public class ClientsManager {

    private static ClientsManager instance;
    private final List<Client> clients = new CopyOnWriteArrayList<>();

    private ClientsManager() {}

    public static ClientsManager getInstance() {
        if (instance == null) {
            instance = new ClientsManager();
        }
        return instance;
    }

    public void addClient(Client client) {
        clients.add(client);
    }

    public boolean isUsernameFree(String username) {
        for(Client client : clients) {
            if(client.getUsername() != null && client.getUsername().equals(username)) {
                return false;
            }
        }
        return true;
    }

    public String[] getUsernames() {
        if(clients.isEmpty()) {
            return new String[0];
        } else {
            ArrayList<String> usernamesArrayList = new ArrayList<>();
            for(Client client : clients) {
                if(client.getUsername() != null) {
                    usernamesArrayList.add(client.getUsername());
                }
            }

            return usernamesArrayList.toArray(new String[0]);
        }
    }

    public void sendMessage(String message, String sender){
        for(Client client : clients) {
            if(client.getUsername() != null && !client.getUsername().equals(sender)) {
                sendString(message, client.getOutputStream());
            }
        }
    }

    public boolean sendPrivateMessage(String message, String recipient){
        boolean userFound = false;
        for(Client client : clients) {
            if(client.getUsername() != null  && client.getUsername().equals(recipient)) {
                sendString(message, client.getOutputStream());
                userFound = true;
                break;

            }

        }
        return userFound;
    }

    public void removeClient(Client client) {
        clients.remove(client);
    }
}
