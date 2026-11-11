package com.example.comp1786.events;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONException;
import org.json.JSONObject;

final class Cloud {
    static final ExecutorService QUEUE = Executors.newSingleThreadExecutor();
    private final Context context;
    private final String base;
    private String token;

    Cloud(Context context, String base) {
        this.context = context.getApplicationContext();
        this.base = base;
    }

    static boolean validBase(String value) {
        return value.matches("https://[a-z0-9-]+(?:\\.firebaseio\\.com|\\.[a-z0-9-]+\\.firebasedatabase\\.app)");
    }

    void signIn(String key, String email, String password) throws IOException, JSONException {
        checkInternet();
        JSONObject credentials = new JSONObject().put("email", email).put("password", password)
                .put("returnSecureToken", true);
        token = new JSONObject(request("POST",
                "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + key,
                credentials)).getString("idToken");
    }

    void upload() throws IOException, JSONException {
        checkInternet();
        JSONObject privateEvents = new JSONObject();
        JSONObject catalogue = new JSONObject();
        try (EventDatabase database = new EventDatabase(context)) {
            for (Event event : database.list()) {
                JSONObject publicEvent = new JSONObject().put("name", event.name).put("date", event.date)
                        .put("location", event.location).put("organiser", event.organiser)
                        .put("type", event.type).put("status", event.status)
                        .put("description", event.description);
                JSONObject sessions = new JSONObject();
                for (Session session : database.sessions(event.id)) {
                    sessions.put("s" + session.id, new JSONObject().put("name", session.name)
                            .put("time", session.time).put("type", session.type)
                            .put("speaker", session.speaker).put("room", session.room)
                            .put("description", session.description));
                }
                if (sessions.length() > 0) publicEvent.put("sessions", sessions);
                JSONObject fullEvent = new JSONObject(publicEvent.toString()).put("email", event.email)
                        .put("phone", event.phone);
                privateEvents.put(event.publicId, fullEvent);
                catalogue.put(event.publicId, publicEvent);
            }
        }
        request("PUT", base + "/comp1786.json?auth=" + token,
                new JSONObject().put("privateEvents", privateEvents).put("catalogue", catalogue));
    }

    private void checkInternet() throws IOException {
        ConnectivityManager connectivity = context.getSystemService(ConnectivityManager.class);
        NetworkCapabilities network = connectivity.getNetworkCapabilities(connectivity.getActiveNetwork());
        if (network == null || !network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
            throw new IOException("Connect to the internet and try again.");
        }
    }

    private static String request(String method, String address, JSONObject body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setRequestMethod(method);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(bytes);
            }
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("Cloud request failed (HTTP " + code + "). Check sign-in and rules.");
            }
            try (InputStream stream = connection.getInputStream();
                 ByteArrayOutputStream result = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                for (int size; (size = stream.read(buffer)) != -1; ) result.write(buffer, 0, size);
                return new String(result.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}
