package dev.kratess.mychat.service;

import dev.kratess.mychat.dao.*;
import dev.kratess.mychat.dto.response.*;
import dev.kratess.mychat.entity.*;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.servlet.SseServlet;

import java.util.Optional;

public class ChatServiceImpl implements ChatService {

    private final MessageDao messageDao;
    private final ChatRequestDao chatRequestDao;
    private final UserChatDao userChatDao;

    public ChatServiceImpl() {
        // Initialize dao
        this.messageDao = new MessageDaoJdbcImpl();
        this.chatRequestDao = new ChatRequestDaoJdbcImpl();
        this.userChatDao = new UserChatDaoImpl();
    }

    @Override
    public boolean request(ChatRequest chatRequest) {
        return chatRequestDao.save(chatRequest);
    }

    @Override
    public boolean postMessage(Chat chat, User user, Message message) {
        boolean ok = messageDao.save(message);

        Optional<UserChat> optionalUserChat = userChatDao.findByUserIdAndChatId(user.getId(), chat.getId());
        if (optionalUserChat.isEmpty()) return false;

        MessageUserResponseDto responseDto = new MessageUserResponseDto(
                new MessageResponseDto(message),
                new UserResponseDto(user),
                new UserChatResponseDto(optionalUserChat.get())
        );
        if (ok) SseServlet.broadcastToChatUsers(chat, "message_created", responseDto);

        return ok;
    }

    @Override
    public boolean deleteMessage(Chat chat, Message message) {
        boolean ok = messageDao.delete(message);

        MessageDeleteResponseDto responseDto = new MessageDeleteResponseDto(message);
        if (ok) SseServlet.broadcastToChatUsers(chat, "message_removed", responseDto);

        return ok;
    }

    @Override
    public boolean containsUser(Chat chat, User user) {
        return userChatDao.findByUserIdAndChatId(user.getId(), chat.getId()).isPresent();
    }

    @Override
    public Optional<ChatRole> getUserRole(Chat chat, User user) {
        Optional<UserChat> optionalUserChat = userChatDao.findByUserIdAndChatId(user.getId(), chat.getId());

        return optionalUserChat.map(UserChat::getRole);
    }

    @Override
    public boolean canUserManageRequests(Chat chat, User user) {
        Optional<ChatRole> optionalChatRole = getUserRole(chat, user);

        return optionalChatRole.map(chatRole -> switch (chatRole) {
            case MOD, ADMIN, OWNER -> true;
            default -> false;
        }).orElse(false);
    }

}
