package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Message;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.entity.UserChat;
import org.apache.commons.lang3.tuple.Triple;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageDao {

    boolean save(Message message);

    Optional<Message> findById(UUID messageId);

    Optional<List<Triple<Message, User, UserChat>>> findMessages(UUID chatId, Date before, int limit);

    boolean delete(Message message);

}