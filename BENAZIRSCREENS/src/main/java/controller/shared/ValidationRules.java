package controller.shared;

import model.repository.UserStore;

/** Reusable input checks used by screen Controllers. */
public final class ValidationRules {
    private ValidationRules() { }

    public static String requiredError(String label, String value) {
        return value == null || value.trim().isEmpty() ? label + " is required." : null;
    }

    public static String nameError(String name) {
        String error = requiredError("Full name", name);
        if (error != null) return error;
        return name.matches("[A-Za-z ]+") ? null : "Name can contain letters and spaces only.";
    }

    public static String emailError(String email) {
        String error = requiredError("Email", email);
        if (error != null) return error;
        String value = email.trim();
        int at = value.indexOf('@');
        int dot = value.lastIndexOf('.');
        if (at <= 0 || at != value.lastIndexOf('@') || dot < at + 2
                || dot == value.length() - 1 || value.contains(" ")) {
            return "Enter an email like name@example.com.";
        }
        return null;
    }

    public static String passwordError(String password) {
        String error = requiredError("Password", password);
        if (error != null) return error;
        return password.length() >= 8 ? null : "Password must have at least 8 characters.";
    }

    public static String nonNegativeNumberError(String label, String value) {
        String error = requiredError(label, value);
        if (error != null) return error;
        try {
            double number = Double.parseDouble(value.trim());
            if (number < 0) return label + " cannot be negative.";
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                return label + " must be a normal number.";
            }
            return null;
        } catch (NumberFormatException e) {
            return label + " must be a number.";
        }
    }

    public static String siblingCountError(String count) {
        if (count == null || "Choose one".equals(count)) {
            return "Choose the number of siblings.";
        }
        if ("0".equals(count) || "1".equals(count) || "2".equals(count)
                || "3".equals(count) || "4 or more".equals(count)) return null;
        return "Choose a number from the list.";
    }

    public static String documentError(String label, String path) {
        if (path == null || path.trim().isEmpty()) return null;
        String lower = path.trim().toLowerCase();
        return lower.endsWith(".pdf") || lower.endsWith(".docx")
                ? null : label + " must be a DOCX file.";
    }

    public static String canonicalStudentId(String typed) {
        if (typed == null) return null;
        for (String id : UserStore.STUDENT_IDS) {
            if (id.equalsIgnoreCase(typed.trim())) return id;
        }
        return null;
    }

    public static boolean approvedCommitteeEmail(String email) {
        if (email == null) return false;
        for (String approved : UserStore.COMMITTEE_EMAILS) {
            if (approved.equalsIgnoreCase(email.trim())) return true;
        }
        return false;
    }
}
