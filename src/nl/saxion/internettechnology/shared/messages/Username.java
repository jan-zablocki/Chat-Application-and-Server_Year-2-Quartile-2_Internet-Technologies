package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Username {
    @JsonProperty("username")
    private final String username;

    @JsonCreator
    public Username(@JsonProperty("username") String username) {
        this.username = username;
    }

    public String toString() {
        return username;
    }
}
