package dev.kratess.mychat.servlet.api;

import dev.kratess.mychat.dao.*;
import dev.kratess.mychat.dto.request.MessageCreateRequestDto;
import dev.kratess.mychat.dto.request.MessageDeleteRequestDto;
import dev.kratess.mychat.dto.request.MessagesRetrieveRequestDto;
import dev.kratess.mychat.dto.response.*;
import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.Message;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.service.ChatService;
import dev.kratess.mychat.service.ChatServiceImpl;
import dev.kratess.mychat.util.ResponseUtil;
import dev.kratess.mychat.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.tuple.Triple;

import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static dev.kratess.mychat.util.Util.parseUUID;

@WebServlet("/api/message")
public class MessageServlet extends HttpServlet {

    private ChatDao chatDao;
    private MessageDao messageDao;
    private UserChatDao userChatDao;

    private ChatService chatService;

    @Override
    public void init() throws ServletException {
        // Initialize dao
        chatDao = new ChatDaoJdbcImpl();
        messageDao = new MessageDaoJdbcImpl();
        userChatDao = new UserChatDaoImpl();

        // Initialize service
        chatService = new ChatServiceImpl();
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
        MessagesRetrieveRequestDto dto = ValidationUtil.validateAndReturn(req, MessagesRetrieveRequestDto.class, res);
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

        if (!chatService.containsUser(chat, user) && !chat.isPublic()) {
            ResponseUtil.forbidden(res);
            return;
        }

        Optional<List<Triple<Message, User, UserChat>>> optionalMessages = messageDao.findMessages(
                chatId,
                before != null ? new Timestamp(before) : null,
                limit
        );
        if (optionalMessages.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }
        List<Triple<Message, User, UserChat>> messages = optionalMessages.get();

        List<MessageUserResponseDto> dtoList = messages.stream()
                .map(messageUserPair ->
                        new MessageUserResponseDto(
                                new MessageResponseDto(messageUserPair.getLeft()),
                                new UserResponseDto(messageUserPair.getMiddle()),
                                new UserChatResponseDto(messageUserPair.getRight())
                        )
                )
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
        MessageCreateRequestDto dto = ValidationUtil.validateAndReturn(req, MessageCreateRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalChatIdUUID = parseUUID(dto.chatId());
        if (optionalChatIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "chatId is not a valid UUID");
            return;
        }
        UUID chatId = optionalChatIdUUID.get();

        String content = dto.content();

        // Logic
        Optional<Chat> optionalChat = chatDao.findById(chatId);
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (!chatService.containsUser(chat, user)) {
            ResponseUtil.forbidden(res);
            return;
        }

        Optional<UserChat> optionalUserChat = userChatDao.findByUserIdAndChatId(user.getId(), chat.getId());
        if (optionalUserChat.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        Message message = new Message(chatId, content, user.getId());
        boolean ok = chatService.postMessage(chat, user, message);
        if (ok) {
            MessageUserResponseDto responseDto = new MessageUserResponseDto(
                    new MessageResponseDto(message),
                    new UserResponseDto(user),
                    new UserChatResponseDto(optionalUserChat.get())
            );
            ResponseUtil.success(res, HttpServletResponse.SC_CREATED, responseDto);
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
        MessageDeleteRequestDto dto = ValidationUtil.validateAndReturn(req, MessageDeleteRequestDto.class, res);
        if (dto == null) return;

        Optional<UUID> optionalMessageIdUUID = parseUUID(dto.messageId());
        if (optionalMessageIdUUID.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_BAD_REQUEST, "messageId is not a valid UUID");
            return;
        }
        UUID messageId = optionalMessageIdUUID.get();

        // Logic
        Optional<Message> optionalMessage = messageDao.findById(messageId);
        if (optionalMessage.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Message not found");
            return;
        }
        Message message = optionalMessage.get();

        Optional<Chat> optionalChat = chatDao.findById(message.getChatId());
        if (optionalChat.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_NOT_FOUND, "Chat not found");
            return;
        }
        Chat chat = optionalChat.get();

        if (!chatService.containsUser(chat, user)) {
            ResponseUtil.forbidden(res);
            return;
        }

        Optional<ChatRole> role = chatService.getUserRole(chat, user);
        if (role.isEmpty()) {
            ResponseUtil.unexpectedError(res);
            return;
        }
        if (role.get() == ChatRole.USER && message.getUserId() != user.getId()) {
            ResponseUtil.forbidden(res);
            return;
        }

        boolean ok = chatService.deleteMessage(chat, message);
        if (ok) {
            MessageDeleteResponseDto responseDto = new MessageDeleteResponseDto(message);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

}