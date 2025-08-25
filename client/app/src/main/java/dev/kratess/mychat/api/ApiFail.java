package dev.kratess.mychat.api;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ApiFail implements ApiResponse {
    private String status;
    private Map<String, String> data;

    /**
     * Returns all error messages as a list of strings, each including the key and message.
     */
    public List<String> getErrorMessagesList() {
        if (data == null || data.isEmpty()) {
            return Collections.emptyList();
        }
        return data.entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isEmpty())
                .map(entry -> entry.getKey() + " " + entry.getValue())
                .collect(Collectors.toList());
    }

    /**
     * Returns all error messages concatenated into a single string separated by "; ".
     */
    public String getAllErrorMessages() {
        List<String> messages = getErrorMessagesList();
        if (messages.isEmpty()) {
            return null;
        }
        return String.join("; ", messages);
    }

    /**
     * Returns only the first error message including the key, or null if none.
     */
    public String getFirstErrorMessage() {
        List<String> messages = getErrorMessagesList();
        return messages.isEmpty() ? null : messages.get(0);
    }

    /**
     * Returns the error message for a specific input field.
     *
     * @param field The input field name.
     * @return The error message or null if none.
     */
    public String getErrorMessageForField(String field) {
        if (data == null || field == null) {
            return null;
        }
        return data.get(field);
    }
}