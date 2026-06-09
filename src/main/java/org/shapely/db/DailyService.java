package org.shapely.db;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;


 // service to fetch daily JSON from Cloud Function.

public class DailyService {

    private static final String BASE_URL =
            "https://us-central1-shapely-d68a9.cloudfunctions.net/getDaily";

    /**
     * Fetch daily challenge JSON string from Cloud Function.
     *
     * @param lang "en" or "es"
     * @return JSON string response
     * @throws Exception if network or server error
     */
    public static String getDaily(String lang) throws Exception {
        String requestUrl = BASE_URL + "?lang=" + lang;

        URL url = new URL(requestUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("Accept", "application/json");

        int status = conn.getResponseCode();

        BufferedReader reader;
        if (status >= 200 && status < 300) {
            reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)
            );
        } else {
            reader = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8)
            );
        }

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();
        conn.disconnect();

        return response.toString();
    }

    /**
     * Convenience helper that fetches the JSON and parses into DailyResponse using Gson.
     *
     * @param lang language code
     * @return DailyResponse or null if parse failed
     * @throws Exception if network error
     */
    public static DailyResponse fetchDailyResponse(String lang) throws Exception {
        String json = getDaily(lang);
        if (json.isEmpty()) return null;
        try {
            Gson gson = new Gson();
            return gson.fromJson(json, DailyResponse.class);
        } catch (JsonSyntaxException ex) {
            ex.printStackTrace();
            return null;
        }
    }
}
