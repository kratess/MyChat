package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.User;

import java.util.*;

public interface ChatDao {

    boolean save(Chat chat, User user);

    boolean update(Chat chat);

    Optional<Chat> findById(UUID id);

    Optional<Chat> findByNameIgnoreCase(String name);

    Optional<LinkedHashMap<Chat, Integer>> findUserChatsPreviewOrderedByLastMessage(User user);

    Optional<List<Chat>> findChatsRanked(String search);

    boolean delete(Chat chat);

}