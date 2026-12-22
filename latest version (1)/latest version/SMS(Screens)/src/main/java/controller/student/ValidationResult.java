package controller.student;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Shared MVC Validation Response Object
// Returned by Controllers and Domain classes to report validation success or specific field errors.
public class ValidationResult {

    private final boolean valid;
    private final String message;
    private final List<String> errors;

    private ValidationResult(boolean valid, String message, List<String> errors) {
        this.valid = valid;
        this.message = message == null ? "" : message;
        this.errors = errors == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(errors));
    }

    public static ValidationResult ok(String message) {
        return new ValidationResult(true, message, Collections.emptyList());
    }

    public static ValidationResult fail(String message) {
        List<String> single = new ArrayList<>();
        if (message != null && !message.trim().isEmpty()) {
            single.add(message.trim());
        }
        return new ValidationResult(false, message, single);
    }

    public static ValidationResult fail(String titleMessage, List<String> errors) {
        String combined = titleMessage;
        if (errors != null && !errors.isEmpty()) {
            combined = titleMessage + "\n- " + String.join("\n- ", errors);
        }
        return new ValidationResult(false, combined, errors);
    }

    public boolean isValid() {
        return valid;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getErrors() {
        return errors;
    }
}

