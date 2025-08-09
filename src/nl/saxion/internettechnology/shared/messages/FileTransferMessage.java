package nl.saxion.internettechnology.shared.messages;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public class FileTransferMessage {
    @JsonProperty("recipient")
    private final String recipient;
    @JsonProperty("sender")
    private final String sender;
    @JsonProperty("filename")
    private String filename;
    @JsonProperty("size")
    private final String size;
    @JsonProperty("checksum")
    private final String checksum;
    @JsonProperty("uuid")
    private final UUID uuid;

    @JsonCreator
    public FileTransferMessage(
            @JsonProperty("recipient") String recipient,
            @JsonProperty("sender") String sender,
            @JsonProperty("filename") String filename,
            @JsonProperty("size") String size,
            @JsonProperty("checksum") String checksum,
            @JsonProperty("uuid") UUID uuid) {
        this.recipient = recipient;
        this.sender = sender;
        this.filename = filename;
        this.size = size;
        this.checksum = checksum;
        this.uuid = uuid;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getFilename() {
        return filename;
    }

    public String getSize() {
        return size;
    }

    public String getChecksum() {
        return checksum;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getSender() {
        return sender;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    @Override
    public String toString() {
        return "FileMessage{" +
                "username='" + recipient + '\'' +
                ", filename='" + filename + '\'' +
                ", size='" + size + '\'' +
                ", checksum='" + checksum + '\'' +
                ", uuid=" + uuid +
                '}';
    }
}
