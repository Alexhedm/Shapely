package org.shapely.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class FirebaseAuthService {

    private static final String API_KEY = "AIzaSyCrAQcOx0uI_Y89uUw3sNv8dXqr-uv91a4";

    private static String idToken;
    private static String userId;

    private static final ObjectMapper mapper = new ObjectMapper();

    public static void login(String email, String password, boolean register)
            throws Exception {

        String endpoint = register
                ? "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key="
                : "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";

        URL url = new URL(endpoint + API_KEY);
        HttpURLConnection con = (HttpURLConnection) url.openConnection();

        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/json");
        con.setDoOutput(true);

        ObjectNode body = mapper.createObjectNode();
        body.put("email", email);
        body.put("password", password);
        body.put("returnSecureToken", true);

        try (OutputStream os = con.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = con.getResponseCode();

        if (code != 200) {
            String error = new String(
                    con.getErrorStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );
            throw new RuntimeException("Firebase Auth error: " + error);
        }


        ObjectNode response = (ObjectNode) mapper.readTree(con.getInputStream());

        idToken = response.get("idToken").asText();
        userId = response.get("localId").asText();
    }
    public static void restore(String uid, String token) {
        userId = uid;
        idToken = token;
    }


    public static String getIdToken() {
        return idToken;
    }

    public static String getUserId() {
        return userId;
    }
}
