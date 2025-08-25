package dev.kratess.mychat.servlet;

import com.google.gson.Gson;
import dev.kratess.mychat.dao.UserChatDao;
import dev.kratess.mychat.dao.UserChatDaoImpl;
import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.util.ResponseUtil;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

@WebServlet(value = "/api/sse", asyncSupported = true)
public class SseServlet extends HttpServlet {

    private static final Gson gson = new Gson();
    private static final Map<Integer, List<AsyncContext>> clients = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private static final UserChatDao userChatDao = new UserChatDaoImpl();

    @Override
    public void init() throws ServletException {
        super.init();

        // Schedule periodic heartbeat to all clients every 10 seconds
        scheduler.scheduleAtFixedRate(this::heartbeat, 10, 10, TimeUnit.SECONDS);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        res.setContentType("text/event-stream");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-cache");
        res.setHeader("Connection", "keep-alive");

        AsyncContext asyncContext = req.startAsync();
        asyncContext.setTimeout(0);

        clients.computeIfAbsent(user.getId(), k -> new CopyOnWriteArrayList<>()).add(asyncContext);

        ServletOutputStream out = res.getOutputStream();

        out.setWriteListener(new WriteListener() {
            @Override
            public void onWritePossible() {
                initBroadcast(user.getId());
            }

            @Override
            public void onError(Throwable t) {
                System.out.println("Client disconnected for userId " + user.getId() + ": " + t.getMessage());
                List<AsyncContext> userClients = clients.get(user.getId());
                if (userClients != null) {
                    userClients.remove(asyncContext);
                    if (userClients.isEmpty()) {
                        clients.remove(user.getId());
                    }
                }
                asyncContext.complete();
            }
        });
    }

    private void heartbeat() {
        Map<String, Object> map = new HashMap<>();
        map.put("type", "heartbeat");
        map.put("timestamp", new Date().getTime());
        String json = gson.toJson(map);

        _broadcastToAll(json);
        System.out.println("Heartbeat sent to " + clients.size() + " users");
    }

    private static void _broadcastToAll(String message) {
        for (int userId : clients.keySet()) {
            _broadcastToUser(userId, message);
        }
    }

    public static void initBroadcast(int userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", "init");
        map.put("timestamp", new Date().getTime());
        String json = gson.toJson(map);

        _broadcastToUser(userId, json);
    }

    public static void broadcastToUser(int userId, String type, Object body) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", type);
        map.put("timestamp", new Date().getTime());
        map.put("data", body);
        String json = gson.toJson(map);

        _broadcastToUser(userId, json);
    }

    private static void _broadcastToUser(int userId, String message) {
        List<AsyncContext> userClients = clients.get(userId);
        if (userClients != null) {
            for (AsyncContext asyncContext : userClients) {
                try {
                    HttpServletResponse response = (HttpServletResponse) asyncContext.getResponse();
                    ServletOutputStream out = response.getOutputStream();
                    String event = "data: " + message + "\n\n";
                    out.write(event.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                } catch (IOException e) {
                    userClients.remove(asyncContext);
                    asyncContext.complete();
                    System.out.println("Removed disconnected client for userId: " + userId);
                }
            }
            if (userClients.isEmpty()) {
                clients.remove(userId);
            }
        }
    }

    public static void broadcastToChatUsers(Chat chat, String type, Object object) {
        Optional<List<UserChat>> optionalUserChats = userChatDao.findAllByChatId(chat);
        if (optionalUserChats.isPresent()) {
            for (UserChat userChat : optionalUserChats.get()) {
                broadcastToUser(userChat.getUserId(), type, object);
            }
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        scheduler.shutdownNow();
        for (List<AsyncContext> userClients : clients.values()) {
            for (AsyncContext asyncContext : userClients) {
                asyncContext.complete();
            }
        }
        clients.clear();
    }

}