package dev.kratess.mychat;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.kratess.mychat.api.SseEvent;
import lombok.Setter;

public class SseClient {

    private static final String TAG = "SSE";
    private static SseClient instance;
    private ExecutorService executor;
    private final List<TypedListener<?>> listeners = new CopyOnWriteArrayList<>();

    private final Gson gson;
    private final String baseUrl;

    @Setter
    @Nullable
    private String token;

    private volatile boolean running = false;

    private SseClient(Context context) {
        this.baseUrl = context.getString(R.string.base_url);
        this.gson = new GsonBuilder()
                .registerTypeAdapter(Date.class, new JsonDeserializer<Date>() {
                    private final SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy, h:mm:ss a", Locale.ENGLISH);

                    @Override
                    public Date deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                            throws JsonParseException {
                        try {
                            // Remove potential strange Unicode spaces
                            String dateStr = json.getAsString().replace("\u202F", " ");
                            return sdf.parse(dateStr);
                        } catch (ParseException e) {
                            throw new JsonParseException(e);
                        }
                    }
                })
                .create();
        SharedPreferences prefs = context.getSharedPreferences("app_auth", Context.MODE_PRIVATE);
        this.token = prefs.getString("jwt_token", null);
    }

    public static synchronized void init(Context context) {
        if (instance == null) {
            instance = new SseClient(context.getApplicationContext());
        }
    }

    public static synchronized SseClient getInstance() {
        if (instance == null) {
            throw new IllegalStateException("NetworkManager not initialized. Call init(context) first.");
        }
        return instance;
    }

    private int startCount = 0; // version of start calls

    public synchronized void start() {
        if (running) {
            Log.d(TAG, "Client already running");
            return;
        }
        running = true;
        startCount++;
        final int thisStart = startCount;
        Log.d(TAG, "start: CREATE THREAD " + thisStart);
        executor = Executors.newSingleThreadExecutor();

        executor.submit(() -> {
            try {
                final String fullUrl = baseUrl + "/api/sse";

                URL url = new URL(fullUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                conn.setRequestProperty("Accept", "text/event-stream");
                conn.setRequestProperty("X-Client-Type", "android");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setReadTimeout(0); // Infinite timeout for SSE connection
                conn.setConnectTimeout(15000);

                conn.connect();

                Log.d(TAG, "Client started");

                InputStream is = conn.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(is));

                StringBuilder eventData = new StringBuilder();
                String line;

                while (running && thisStart == startCount && (line = reader.readLine()) != null) {
                    if (line.isEmpty()) {
                        String event = eventData.toString();
                        eventData.setLength(0);

                        new Handler(Looper.getMainLooper()).post(() -> {
                            try {
                                JsonObject jsonObject = JsonParser.parseString(event).getAsJsonObject();
                                String eventType = jsonObject.get("type").getAsString();
                                long eventTimestamp = jsonObject.get("timestamp").getAsLong();
                                JsonElement jsonData = jsonObject.get("data");

                                for (TypedListener<?> typedListener : listeners) {
                                    if (typedListener.eventType.equals(eventType)) {
                                        deliverEvent(typedListener, eventType, eventTimestamp, jsonData);
                                    }
                                }

                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing event", e);
                            }
                        });

                    } else if (line.startsWith("data:")) {
                        eventData.append(line.substring(5).trim());
                        eventData.append("\n");
                    }
                }

                if (!running) {
                    Log.d(TAG, "Connection closed by client");
                }

                reader.close();
                conn.disconnect();

            } catch (Exception ex) {
                Log.d(TAG, "Exception");
                if (running) {
                    ex.printStackTrace();
                    Log.e(TAG, ex.getMessage(), ex);
                }
            } finally {
                synchronized (this) {
                    if (thisStart == startCount) {
                        running = false;
                        Log.d(TAG, "Thread finished and cleaned up");
                    } else {
                        Log.d(TAG, "Thread finishing but new start was called meanwhile, skip resetting running");
                    }
                }
            }
        });
    }

    public synchronized void stop() {
        if (!running) return;
        running = false;
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        listeners.clear();
        Log.d(TAG, "Client stopped");
    }

    private <T> void deliverEvent(TypedListener<T> listener, String eventType, long eventTimestamp, JsonElement jsonData) {
        T data = gson.fromJson(jsonData, listener.clazz);
        SseEvent<T> sseEvent = new SseEvent<>(eventType, eventTimestamp, data);

        listener.callback.onEvent(sseEvent);
    }

    public <T> void registerListener(String eventType, Class<T> clazz, SseCallback<T> callback) {
        listeners.add(new TypedListener<>(eventType, clazz, callback));
    }

    public interface SseCallback<T> {

        void onEvent(SseEvent<T> event);

    }

    public class TypedListener<T> {

        public final String eventType;
        public final Class<T> clazz;
        public final SseCallback<T> callback;

        public TypedListener(String eventType, Class<T> clazz, SseCallback<T> callback) {
            this.eventType = eventType;
            this.clazz = clazz;
            this.callback = callback;
        }

    }

}