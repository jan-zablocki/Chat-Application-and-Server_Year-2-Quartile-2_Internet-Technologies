package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Code {
    @JsonProperty("code")
    private final int code;

    @JsonCreator
    public Code(@JsonProperty("code") int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    @Override
    public String toString() {
        return Integer.toString(code);
    }
}
