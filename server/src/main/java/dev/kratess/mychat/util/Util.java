package dev.kratess.mychat.util;

import java.util.Optional;
import java.util.UUID;

public class Util {
    // Prevent instantiation
    private Util() {
    }

    public static Optional<UUID> parseUUID(String str) {
        if (str == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(str));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
