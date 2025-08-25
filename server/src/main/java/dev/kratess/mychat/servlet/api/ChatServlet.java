package dev.kratess.mychat.servlet.api;

import dev.kratess.mychat.dao.*;
import dev.kratess.mychat.dto.request.ChatCreateRequestDto;
import dev.kratess.mychat.dto.request.ChatDeleteRequestDto;
import dev.kratess.mychat.dto.request.ChatPatchRequestDto;
import dev.kratess.mychat.dto.request.ChatRetrieveRequestDto;
import dev.kratess.mychat.dto.response.ChatPreviewResponseDto;
import dev.kratess.mychat.dto.response.ChatResponseDto;
import dev.kratess.mychat.dto.response.ChatUserResponseDto;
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

import java.io.IOException;
import java.util.*;

import static dev.kratess.mychat.util.Util.parseUUID;

@WebServlet("/api/chat")
public class ChatServlet extends HttpServlet {

    private ChatService chatService;
    private ChatDao chatDao;
    private ChatRequestDao chatRequestDao;
    private UserChatDao userChatDao;

    @Override
    public void init() {
        // Initialize service
        this.chatService = new ChatServiceImpl();

        // Initialize dao
        this.chatDao = new ChatDaoJdbcImpl();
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
        ChatRetrieveRequestDto dto = ValidationUtil.validateAndReturn(req, ChatRetrieveRequestDto.class, res);
        if (dto == null) return;

        Long before = dto.before();

        // Logic
        if (dto.chatId() != null) {
            // Retrieve one chat
            Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
            if (optionalChatIdUUID.isEmpty()) {
                ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
                return;
            }
            UUID chatId = optionalChatIdUUID.get();

            Optional<Chat> optionalChat = chatDao.findById(chatId);
            if (optionalChat.isPresent()) {
                Chat chat = optionalChat.get();

                Optional<ChatRole> optionalChatRole = chatService.getUserRole(chat, user);
                Optional<ChatRequest> optionalChatRequest = chatRequestDao.find(user.getId(), chat.getId());

                ChatResponseDto chatResponseDto = new ChatResponseDto(chat);
                ChatUserResponseDto responseDto = new ChatUserResponseDto(
                        chatResponseDto,
                        optionalChatRole.orElse(null),
                        user.getId(),
                        optionalChatRequest.isPresent()

                );
                ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
            } else {
                ResponseUtil.unexpectedError(res);
            }
        }
        if (dto.search() != null) {
            // Retrieve ranking
            Optional<List<Chat>> optionalChats = chatDao.findChatsRanked(dto.search());
            if (optionalChats.isPresent()) {
                List<Chat> chatMap = optionalChats.get();

                List<ChatPreviewResponseDto> responseDto = chatMap.stream().map(entry -> new ChatPreviewResponseDto(
                        entry,
                        -1
                )).toList();

                ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
            } else {
                ResponseUtil.unexpectedError(res);
            }
        } else {
            // Retrieve user chats
            Optional<LinkedHashMap<Chat, Integer>> optionalChatIntegerMap =
                    chatDao.findUserChatsPreviewOrderedByLastMessage(user);
            if (optionalChatIntegerMap.isPresent()) {
                Map<Chat, Integer> chatMap = optionalChatIntegerMap.get();

                List<ChatPreviewResponseDto> responseDto =
                        chatMap.entrySet().stream().map(entry -> new ChatPreviewResponseDto(
                                entry.getKey(),
                                entry.getValue()
                        )).toList();

                ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
            } else {
                ResponseUtil.unexpectedError(res);
            }
        }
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
        ChatCreateRequestDto dto = ValidationUtil.validateAndReturn(req, ChatCreateRequestDto.class, res);
        if (dto == null) return;

        String name = dto.name();
        String description = dto.description();
        boolean isPublic = dto.isPublic();

        // Logic
        if (chatDao.findByNameIgnoreCase(name).isPresent()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat with same name already exists");
            return;
        }

        Chat chat = new Chat(name, description, isPublic);
        boolean ok = chatDao.save(chat, user);
        if (ok) {
            ChatResponseDto responseDto = new ChatResponseDto(chat);
            ResponseUtil.success(res, HttpServletResponse.SC_CREATED, responseDto);
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Get dto values
        ChatPatchRequestDto dto = ValidationUtil.validateAndReturn(req, ChatPatchRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        String name = dto.name();
        String description = dto.description();
        boolean isPublic = dto.isPublic();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        Optional<ChatRole> role = chatService.getUserRole(chat, user);
        if (role.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }
        if (role.get() != ChatRole.OWNER) {
            ResponseUtil.forbidden(res);
            return;
        }

        if (!Objects.equals(chat.getName(), name) && chatDao.findByNameIgnoreCase(name).isPresent()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat with same name already exists");
            return;
        }

        Chat newChat = new Chat(chat.getId(), name, description, isPublic);
        boolean ok = chatDao.update(newChat);
        boolean ok2 = true;
        if (!chat.isPublic() && isPublic) {
            // From private to public
            ok2 = chatRequestDao.acceptAllRequests(chat.getId());
        }
        if (ok && ok2) {
            ChatResponseDto responseDto = new ChatResponseDto(newChat);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
        } else {
            ResponseUtil.unexpectedError(res);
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
        ChatDeleteRequestDto dto = ValidationUtil.validateAndReturn(req, ChatDeleteRequestDto.class, res);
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

        if (!chatService.containsUser(chat, user)) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_ACCEPTABLE, "User not in chat");
            return;
        }

        Optional<ChatRole> optionalRole = chatService.getUserRole(chat, user);
        if (optionalRole.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }
        ChatRole role = optionalRole.get();

        if (role == ChatRole.OWNER) {
            // Delte chat
            boolean ok = chatDao.delete(chat);
            if (ok) {
                ResponseUtil.ok(res);
            } else {
                ResponseUtil.unexpectedError(res);
            }
        } else {
            // Quit chat
            boolean ok = userChatDao.delete(new UserChat(user.getId(), chat.getId(), role));
            if (ok) {
                ResponseUtil.ok(res);
            } else {
                ResponseUtil.unexpectedError(res);
            }
        }
    }

}