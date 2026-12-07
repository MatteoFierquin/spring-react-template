package dev.template.api.common.error;

import java.util.Locale;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;

/**
 * Turns a constraint violation into a stable code: the constraint name in snake_case
 * ({@code NotBlank} becomes {@code not_blank}). A custom message that is not a {@code {...}} template
 * is used as the code itself, so {@code @Pattern(message = "password.too_weak")} yields that code.
 */
public final class ValidationCodes {

    private ValidationCodes() {}

    public static String of(MessageSourceResolvable error) {
        String message = error.getDefaultMessage();
        if (message != null && !message.isBlank() && !message.contains(" ") && !message.startsWith("{")) {
            return message;
        }
        String[] codes = error.getCodes();
        String constraint = codes != null && codes.length > 0 ? codes[codes.length - 1] : "invalid";
        if (error instanceof FieldError fe && fe.isBindingFailure()) {
            return "type_mismatch";
        }
        return snake(constraint);
    }

    public static String snake(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }
}
