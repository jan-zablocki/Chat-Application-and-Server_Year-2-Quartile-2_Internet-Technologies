package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Usernames {
    @JsonProperty("usernames")
    private String[] usernames;

    @JsonCreator
    public Usernames(@JsonProperty("usernames") String[] usernames) {
        this.usernames = usernames;
    }

    public String[] getUsernames() {
        return usernames;
    }

}