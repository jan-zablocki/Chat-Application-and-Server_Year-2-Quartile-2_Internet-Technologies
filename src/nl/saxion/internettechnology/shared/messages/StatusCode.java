package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public class StatusCode {
    @JsonProperty("status")
    private final String status;
    @JsonProperty("code")
    private final int code;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("username")
    private final String username;

    public StatusCode(String status, int code) {
        this(status, code, null); // Calls the main constructor, setting username to null
    }

    @JsonCreator
    public StatusCode(@JsonProperty("status") String status, @JsonProperty("code") int code, @JsonProperty("username") String username) {
        this.status = status;
        this.code = code;
        this.username = username;
    }

    public String getStatus() {
        return status;
    }

    public int getCode() {
        return code;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public String toString() {
        return "Status: " + status + ", Code: " + code +
                (username != null ? ", Username: " + username : "");
    }
}