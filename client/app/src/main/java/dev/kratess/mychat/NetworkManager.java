package dev.kratess.mychat;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.dto.AuthResponseDto;
import dev.kratess.mychat.dto.ChatPreviewResponseDto;
import dev.kratess.mychat.dto.ChatResponseDto;
import dev.kratess.mychat.dto.ChatUserResponseDto;
import dev.kratess.mychat.dto.MessageDeleteResponseDto;
import dev.kratess.mychat.dto.MessageUserResponseDto;
import dev.kratess.mychat.dto.RequestChatResponseDto;
import dev.kratess.mychat.dto.UserResponseDto;
import lombok.Getter;

public class NetworkManager {

    private static NetworkManager instance;
    private final ExecutorService executor;

    private final Gson gson;
    private final String baseUrl;

    @Getter
    @Nullable
    private String token;

    public void setToken(@Nullable String token) {
        this.token = token;
    }

    private NetworkManager(Context context) {
        this.executor = Executors.newSingleThreadExecutor();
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
            instance = new NetworkManager(context.getApplicationContext());
        }
    }

    public static synchronized NetworkManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("NetworkManager not initialized. Call init(context) first.");
        }
        return instance;
    }

    public <T> void signIn(@NonNull String username, @NonNull String password, Callback<AuthResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("username", username);
        params.put("password", password);

        sendRequest("POST", "/auth/signin", params, AuthResponseDto.class, callback);
    }

    public void signUp(@NonNull String username, @NonNull String password, Callback<AuthResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("username", username);
        params.put("password", password);

        sendRequest("POST", "/auth/signup", params, AuthResponseDto.class, callback);
    }

    public void signOut(Callback<Object> callback) {
        sendRequest("POST", "/auth/signout", null, Object.class, callback);
    }

    public void getMe(Callback<UserResponseDto> callback) {
        sendRequest("GET", "/auth/me", null, UserResponseDto.class, callback);
    }

    public void changePropic(File imageFile, Callback<UserResponseDto> callback) {
        Map<String, File> fileParams = new HashMap<>();
        fileParams.put("file", imageFile);

        sendMultipart("POST", "/api/user/propic", fileParams, UserResponseDto.class, callback);
    }

    public void deletePropic(Callback<UserResponseDto> callback) {
        sendRequest("DELETE", "/api/user/propic", null, UserResponseDto.class, callback);
    }

    public void changeUsername(String username, Callback<UserResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("username", username);

        sendRequest("PATCH", "/api/user", params, UserResponseDto.class, callback);
    }

    public <T> void getChat(@NonNull UUID chatId, Callback<ChatUserResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());

        sendRequest("GET", "/api/chat", params, ChatUserResponseDto.class, callback);
    }

    public <T> void getChats(@Nullable String search, Callback<ChatPreviewResponseDto[]> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("search", search);

        sendRequest("GET", "/api/chat", params, ChatPreviewResponseDto[].class, callback);
    }

    public <T> void createChat(@NonNull String name, String description, boolean isPublic, Callback<ChatResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("name", name);
        params.put("description", description);
        params.put("isPublic", String.valueOf(isPublic));

        sendRequest("POST", "/api/chat", params, ChatResponseDto.class, callback);
    }

    public <T> void updateChat(@NonNull UUID chatId, @NonNull String name, String description, boolean isPublic, Callback<ChatResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("name", name);
        params.put("description", description);
        params.put("isPublic", String.valueOf(isPublic));

        sendRequest("PATCH", "/api/chat", params, ChatResponseDto.class, callback);
    }

    public <T> void deleteChat(@NonNull UUID chatId, Callback<Object> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());

        sendRequest("DELETE", "/api/chat", params, Object.class, callback);
    }

    public <T> void askChatRequest(@NonNull UUID chatId, Callback<Object> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());

        sendRequest("POST", "/api/chat/request", params, Object.class, callback);
    }

    public <T> void withdrawChatRequest(@NonNull UUID chatId, Callback<Object> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());

        sendRequest("DELETE", "/api/chat/request", params, Object.class, callback);
    }

    public <T> void getRequests(@NonNull UUID chatId, @Nullable Date before, int limit, Callback<RequestChatResponseDto[]> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("before", before != null ? String.valueOf(before.getTime()) : null);
        params.put("limit", String.valueOf(limit));

        sendRequest("GET", "/api/chat/request", params, RequestChatResponseDto[].class, callback);
    }

    public <T> void rejectRequest(@NonNull UUID chatId, int userId, Callback<Object> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("userId", String.valueOf(userId));

        sendRequest("DELETE", "/api/chat/request", params, Object.class, callback);
    }

    public <T> void acceptRequest(@NonNull UUID chatId, int userId, Callback<Object> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("userId", String.valueOf(userId));

        sendRequest("PUT", "/api/chat/request", params, Object.class, callback);
    }

    public <T> void getMessages(@NonNull UUID chatId, @Nullable Date before, int limit, Callback<MessageUserResponseDto[]> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("before", before != null ? String.valueOf(before.getTime()) : null);
        params.put("limit", String.valueOf(limit));

        sendRequest("GET", "/api/message", params, MessageUserResponseDto[].class, callback);
    }

    public <T> void postMessage(@NonNull UUID chatId, @NonNull String content, Callback<MessageUserResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("chatId", chatId.toString());
        params.put("content", content);

        sendRequest("POST", "/api/message", params, MessageUserResponseDto.class, callback);
    }

    public <T> void deleteMessage(@NonNull UUID messageId, Callback<MessageDeleteResponseDto> callback) {
        Map<String, String> params = new HashMap<>();
        params.put("messageId", messageId.toString());

        sendRequest("DELETE", "/api/message", params, MessageDeleteResponseDto.class, callback);
    }

    private <T> void sendRequest(String method, String path, Map<String, String> params, Class<T> clazz, Callback<T> callback) {
        _sendRequest(method, path, params, null, clazz, callback);
    }

    private <T> void sendMultipart(String method, String path, Map<String, File> fileParams, Class<T> clazz, Callback<T> callback) {
        _sendRequest(method, path, null, fileParams, clazz, callback);
    }

    private <T> void _sendRequest(
            String method,
            String path,
            @Nullable Map<String, String> params,
            @Nullable Map<String, File> fileParams,
            Class<T> clazz,
            Callback<T> callback
    ) {
        executor.submit(() -> {
            try {
                boolean isMultiPart = fileParams != null;
                String fullUrl = baseUrl + path;

                if (!isMultiPart) {
                    fullUrl += "?" + getParamsString(params);
                }

                URL url = new URL(fullUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod(method);

                conn.setRequestProperty("X-Client-Type", "android");
                conn.setRequestProperty("Authorization", "Bearer " + token);

                if (isMultiPart) {
                    conn.setDoOutput(true);

                    // Multipart
                    String boundary = "===" + System.currentTimeMillis() + "===";
                    conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                    try (DataOutputStream dos = new DataOutputStream(conn.getOutputStream())) {
                        // Write string params
                        if (params != null) {
                            for (Map.Entry<String, String> entry : params.entrySet()) {
                                dos.writeBytes("--" + boundary + "\r\n");
                                dos.writeBytes("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"\r\n\r\n");
                                dos.writeBytes(entry.getValue() + "\r\n");
                            }
                        }

                        // Write file params
                        for (Map.Entry<String, File> fileEntry : fileParams.entrySet()) {
                            String fieldName = fileEntry.getKey();
                            File file = fileEntry.getValue();
                            String fileName = file.getName();
                            String mimeType = guessMimeType(fileName);

                            dos.writeBytes("--" + boundary + "\r\n");
                            dos.writeBytes("Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + fileName + "\"\r\n");
                            dos.writeBytes("Content-Type: " + mimeType + "\r\n\r\n");

                            try (FileInputStream fis = new FileInputStream(file)) {
                                byte[] buffer = new byte[4096];
                                int bytesRead;
                                while ((bytesRead = fis.read(buffer)) != -1) {
                                    dos.write(buffer, 0, bytesRead);
                                }
                            }
                            dos.writeBytes("\r\n");
                        }

                        dos.writeBytes("--" + boundary + "--\r\n");
                        dos.flush();
                    }
                }

                int responseCode = conn.getResponseCode();

                InputStream is;
                if (responseCode >= HttpURLConnection.HTTP_BAD_REQUEST) {
                    // If error code (4xx, 5xx), read from error stream
                    is = conn.getErrorStream();
                } else {
                    // Normal stream
                    is = conn.getInputStream();
                }

                BufferedReader in = new BufferedReader(new InputStreamReader(is));
                StringBuilder response = new StringBuilder();
                String line;

                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
                in.close();

                new Handler(Looper.getMainLooper()).post(() -> {
                    String jsonString = response.toString();

                    try {
                        JsonObject jsonObject = gson.fromJson(jsonString, JsonObject.class);

                        if (!jsonObject.has("status")) {
                            callback.onException(new Exception("Missing 'status' field in response"));
                            return;
                        }

                        String status = jsonObject.get("status").getAsString();

                        switch (status) {
                            case "success":
                                ApiSuccess<T> success = gson.fromJson(
                                        jsonString,
                                        TypeToken.getParameterized(ApiSuccess.class, clazz).getType()
                                );
                                callback.onSuccess(success);
                                break;

                            case "fail":
                                ApiFail fail = gson.fromJson(jsonString, ApiFail.class);
                                callback.onFail(fail);
                                break;

                            case "error":
                                ApiError error = gson.fromJson(jsonString, ApiError.class);
                                callback.onError(error);
                                break;

                            default:
                                callback.onException(new Exception("Unknown status: " + status));
                                break;
                        }
                    } catch (JsonSyntaxException ex) {
                        // Parsing failed, fallback to raw string
                        callback.onException(ex);
                    }
                });
            } catch (Exception ex) {
                ex.printStackTrace();

                new Handler(Looper.getMainLooper()).post(() -> {
                    callback.onException(ex);
                });
            }
        });
    }

    private String getParamsString(@Nullable Map<String, String> params) throws UnsupportedEncodingException {
        if (params == null) return "";

        StringBuilder result = new StringBuilder();

        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null) {
                continue; // skip null values
            }
            if (result.length() > 0) {
                result.append("&");
            }
            result.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
            result.append("=");
            result.append(URLEncoder.encode(entry.getValue(), "UTF-8"));
        }

        return result.toString();
    }

    private String guessMimeType(String fileName) {
        String type = URLConnection.guessContentTypeFromName(fileName);
        if (type == null) {
            return "application/octet-stream";
        }
        return type;
    }

    public interface Callback<T> {

        void onSuccess(ApiSuccess<T> result);

        void onFail(ApiFail result);

        void onError(ApiError result);

        void onException(Exception ex);

    }

}