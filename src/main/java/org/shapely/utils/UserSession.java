package org.shapely.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public class UserSession {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Path SESSION_FILE =
            Path.of(System.getProperty("user.home"), ".shapely", "session.json");

    public static void save(String uid, String idToken, String email) {
        try {
            Files.createDirectories(SESSION_FILE.getParent());

            ObjectNode node = mapper.createObjectNode();
            node.put("uid", uid);
            node.put("idToken", idToken);
            node.put("email", email);
            node.put("language", LanguageManager.getCurrentLang().name());

            mapper.writeValue(SESSION_FILE.toFile(), node);
        } catch (Exception ignored) {}
    }

    public static void saveLanguage() {
        try {
            Files.createDirectories(SESSION_FILE.getParent());

            ObjectNode node = load();
            if (node == null) {
                node = mapper.createObjectNode();
            }

            node.put("language", LanguageManager.getCurrentLang().name());

            mapper.writeValue(SESSION_FILE.toFile(), node);
        } catch (Exception ignored) {}
    }

    public static ObjectNode load() {
        try {
            File file = SESSION_FILE.toFile();
            if (!file.exists()) return null;
            return (ObjectNode) mapper.readTree(file);
        } catch (Exception e) {
            return null;
        }
    }

    public static void clear() {
        try {
            Files.deleteIfExists(SESSION_FILE);
        } catch (Exception ignored) {}
    }
}
