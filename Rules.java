/** Small, shared checks used by the screen Controllers. */
public final class Rules {
    private Rules() { }

    public static String requiredError(String fieldName, String value) {
        if (value == null || value.trim().isEmpty()) {
            return fieldName + " is required.";
        }
        return null;
    }

    public static String nameError(String name) {
        return requiredError("Full name", name);
    }

    public static String emailError(String email) {
        String error = requiredError("Email", email);
        if (error != null) return error;

        String value = email.trim();
        int at = value.indexOf('@');
        int lastAt = value.lastIndexOf('@');
        int dot = value.lastIndexOf('.');
        if (at <= 0 || at != lastAt || dot < at + 2 || dot == value.length() - 1
                || value.contains(" ")) {
            return "Enter an email like name@example.com.";
        }
        return null;
    }

    public static String passwordError(String password) {
        String error = requiredError("Password", password);
        if (error != null) return error;
        if (password.length() < 8) {
            return "Password must have at least 8 characters.";
        }
        return null;
    }

    public static String nonNegativeNumberError(String fieldName, String value) {
        String error = requiredError(fieldName, value);
        if (error != null) return error;

        try {
            double number = Double.parseDouble(value.trim());
            if (number < 0) {
                return fieldName + " cannot be negative.";
            }
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                return fieldName + " must be a normal number.";
            }
        } catch (NumberFormatException e) {
            return fieldName + " must be a number.";
        }
        return null;
    }

    public static String siblingCountError(String count) {
        if (count == null || "Choose one".equals(count)) {
            return "Choose the number of siblings.";
        }
        if ("0".equals(count) || "1".equals(count) || "2".equals(count)
                || "3".equals(count) || "4 or more".equals(count)) {
            return null;
        }
        return "Choose a number from the list.";
    }

    /** Checks a file name when one is entered; required-file decisions stay with the project rules. */
    public static String documentError(String fieldName, String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) return null;
        String lowerName = fileName.trim().toLowerCase();
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".docx")) {
            return fieldName + " must be a DOCX file.";
        }
        return null;
    }
}

