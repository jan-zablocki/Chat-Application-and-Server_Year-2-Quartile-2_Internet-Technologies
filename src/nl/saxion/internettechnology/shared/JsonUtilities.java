package nl.saxion.internettechnology.shared;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonUtilities {
    public static boolean isValidJSON(String json) {
        if (json == null || json.trim().isEmpty()) {
            return false;
        }

        ObjectMapper objectMapper = new ObjectMapper();
        try {
            objectMapper.readTree(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static <T> boolean isValidJSON(String json, Class<T> item){
        if (json == null || json.trim().isEmpty()) {
            return false;
        }

        ObjectMapper objectMapper = new ObjectMapper();
        try {
            objectMapper.readValue(json, item);
            return true;
        } catch (Exception e) {
            return false;
        }

    }

    public static String toJSON(Object object) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static <T> T fromJSON(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse JSON into " + clazz.getName() + e);
        }
    }
}
