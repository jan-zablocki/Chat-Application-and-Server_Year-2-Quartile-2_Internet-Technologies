package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Status {
    @JsonProperty("status")
    private final String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("username")
    private final String username;

    public Status(String status) {
        this(status, null);
    }

    @JsonCreator
    public Status(@JsonProperty("status") String status, @JsonProperty("username") String username) {
        this.status = status;
        this.username = username;
    }


    public String getStatus() {
        return status;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public String toString() {
        return status;
    }
}
