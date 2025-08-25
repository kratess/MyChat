package dev.kratess.mychat.util;

import com.google.gson.Gson;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.hc.core5.http.impl.EnglishReasonPhraseCatalog;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ResponseUtil {
    private static final Gson gson = new Gson();

    // Prevent instantiation
    private ResponseUtil() {
    }

    public static void success(HttpServletResponse res, int statusCode, Object data) throws IOException {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "success");
        map.put("data", data);

        writeJsonResponse(res, statusCode, map);
    }

    public static void fail(HttpServletResponse res, int statusCode, Map<String, String> data) throws IOException {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "fail");
        map.put("data", data);

        writeJsonResponse(res, statusCode, map);
    }

    public static void error(HttpServletResponse res, int statusCode, String message) throws IOException {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "error");
        map.put("message", message);

        writeJsonResponse(res, statusCode, map);
    }

    public static void ok(HttpServletResponse res) throws IOException {
        success(res, 200, new Object());
    }

    public static void unexpectedError(HttpServletResponse res) throws IOException {
        error(res, 500, "An unexpected error occurred");
    }

    public static void forbidden(HttpServletResponse res) throws IOException {
        error(res, 403, "You don't have enough permissions!");
    }

    private static void writeJsonResponse(HttpServletResponse res, int statusCode, Map<String, Object> body) throws IOException {
        res.setContentType("application/json");
        res.setStatus(statusCode);

        String json = gson.toJson(body);
        try (PrintWriter writer = res.getWriter()) {
            writer.write(json);
        }
    }
}