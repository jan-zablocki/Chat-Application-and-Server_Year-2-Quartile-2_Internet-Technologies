package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class UserMessage {
    @JsonProperty("username")
    private final String username;
    @JsonProperty("message")
    private final String message;

    @JsonCreator
    public UserMessage(@JsonProperty("username") String username, @JsonProperty("message") String message) {
        this.username = username;
        this.message = message;
    }

    public String getUsername() {
        return username;
    }

    public String getMessage() {
        return message;
    }

    public String toString(){
        return username + ": " + message;
    }
}
