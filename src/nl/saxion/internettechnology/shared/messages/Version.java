package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Version {
    @JsonProperty("version")
    private final String version;

    @JsonCreator
    public Version(@JsonProperty("version") String version) {
        this.version = version;
    }

    public String toString() {
        return version;
    }
}
