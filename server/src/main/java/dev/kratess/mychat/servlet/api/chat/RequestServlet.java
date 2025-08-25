package dev.kratess.mychat.servlet.api.chat;

import dev.kratess.mychat.dao.*;
import dev.kratess.mychat.dto.request.RequestChatCreateRequestDto;
import dev.kratess.mychat.dto.request.RequestChatDeleteRequestDto;
import dev.kratess.mychat.dto.request.RequestChatRetrieveRequestDto;
import dev.kratess.mychat.dto.response.RequestChatResponseDto;
import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.ChatRequest;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.service.ChatService;
import dev.kratess.mychat.service.ChatServiceImpl;
import dev.kratess.mychat.util.ResponseUtil;
import dev.kratess.mychat.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.tuple.Pair;

import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static dev.kratess.mychat.util.Util.parseUUID;

@WebServlet("/api/chat/request")
public class RequestServlet extends HttpServlet {

    private ChatService chatService;
    private ChatDao chatDao;
    private UserDao userDao;
    private ChatRequestDao chatRequestDao;
    private UserChatDao userChatDao;

    @Override
    public void init() {
        // Initialize service
        this.chatService = new ChatServiceImpl();

        // Initialize dao
        this.chatDao = new ChatDaoJdbcImpl();
        this.userDao = new UserDaoJdbcImpl();
        this.chatRequestDao = new ChatRequestDaoJdbcImpl();
        this.userChatDao = new UserChatDaoImpl();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Get dto values
        RequestChatRetrieveRequestDto dto = ValidationUtil.validateAndReturn(
                req,
                RequestChatRetrieveRequestDto.class,
                res
        );
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        Long before = dto.before();
        int limit = dto.limit();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (!chatService.canUserManageRequests(chat, user)) {
            ResponseUtil.forbidden(res);
            return;
        }

        Optional<List<Pair<Chat, User>>> optionalChatRequestList = chatRequestDao.findRecentByChatId(
                chat.getId(),
                before != null ? new Timestamp(before) : null,
                limit
        );
        if (optionalChatRequestList.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }
        List<Pair<Chat, User>> chatRequests = optionalChatRequestList.get();

        List<RequestChatResponseDto> dtoList = chatRequests.stream()
                .map(p -> new RequestChatResponseDto(p.getLeft(), p.getRight()))
                .toList();
        ResponseUtil.success(res, HttpServletResponse.SC_OK, dtoList);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Get dto values
        RequestChatCreateRequestDto dto = ValidationUtil.validateAndReturn(req, RequestChatCreateRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (chatService.containsUser(chat, user)) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_ACCEPTABLE, "User already in chat");
            return;
        }

        if (chat.isPublic()) {
            // Public chat request automatic accept
            boolean ok = userChatDao.save(new UserChat(user.getId(), chatId, ChatRole.USER));
            if (ok) {
                //RequestChatResponseDto responseDto = new RequestChatResponseDto(chatRequest);
                ResponseUtil.success(res, HttpServletResponse.SC_CREATED, new Object());
            } else {
                ResponseUtil.unexpectedError(res);
            }
        } else {
            // Private chat need acceptance
            Optional<ChatRequest> chatRequestOptional = chatRequestDao.find(user.getId(), chat.getId());
            if (chatRequestOptional.isPresent()) {
                ResponseUtil.error(res, HttpServletResponse.SC_NOT_ACCEPTABLE, "ChatRequest already exists");
                return;
            }

            ChatRequest chatRequest = new ChatRequest(user.getId(), chat.getId());
            boolean ok = chatService.request(chatRequest);
            if (ok) {
                //RequestChatResponseDto responseDto = new RequestChatResponseDto(chatRequest);
                ResponseUtil.success(res, HttpServletResponse.SC_CREATED, new Object());
            } else {
                ResponseUtil.unexpectedError(res);
            }
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Get dto values
        RequestChatDeleteRequestDto dto = ValidationUtil.validateAndReturn(req, RequestChatDeleteRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        int userId = dto.userId() == null ? user.getId() : dto.userId();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (userId != user.getId()) {
            // Authorized chat member deletes request
            if (!chatService.canUserManageRequests(chat, user)) {
                ResponseUtil.forbidden(res);
                return;
            }
        }

        Optional<ChatRequest> chatRequestOptional = chatRequestDao.find(userId, chatId);
        if (chatRequestOptional.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "ChatRequest not found");
            return;
        }
        ChatRequest chatRequest = chatRequestOptional.get();

        boolean ok = chatRequestDao.delete(chatRequest);
        if (ok) {
            //RequestChatResponseDto responseDto = new RequestChatResponseDto(chatRequest);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, new Object());
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Get dto values
        RequestChatDeleteRequestDto dto = ValidationUtil.validateAndReturn(req, RequestChatDeleteRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        int userId = dto.userId();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (userId != user.getId()) {
            // Authorized chat member deletes request
            if (!chatService.canUserManageRequests(chat, user)) {
                ResponseUtil.forbidden(res);
                return;
            }
        }

        Optional<ChatRequest> chatRequestOptional = chatRequestDao.find(userId, chatId);
        if (chatRequestOptional.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "ChatRequest not found");
            return;
        }
        ChatRequest chatRequest = chatRequestOptional.get();

        boolean ok = chatRequestDao.delete(chatRequest);
        boolean ok2 = userChatDao.save(new UserChat(chatRequest.getUserId(), chatRequest.getChatId(), ChatRole.USER));
        if (ok && ok2) {
            //RequestChatResponseDto responseDto = new RequestChatResponseDto(chatRequest);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, new Object());
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

}