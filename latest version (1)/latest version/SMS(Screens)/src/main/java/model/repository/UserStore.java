package model.repository;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Shared role labels, allowed account lists, and the account for the current session. */
public final class UserStore {
    private UserStore() { }

    public static final String ROLE_STUDENT = "Student";
    public static final String ROLE_COMMITTEE = "Committee Member";

    public static final String[] STUDENT_IDS = {
        "2024-CS-101", "2024-CS-102", "2024-CS-103", "2024-CS-104", "2024-CS-105"
    };
    public static final String[] COMMITTEE_EMAILS = {
        "member1@example.com", "member2@example.com", "member3@example.com"
    };

    public static User currentUser;

    private static final Map<String, Set<String>> ELIGIBLE_CATEGORIES_BY_STUDENT = new ConcurrentHashMap<>();
    private static final Map<String, EligibilitySnapshot> ELIGIBILITY_BY_STUDENT = new ConcurrentHashMap<>();

    public static void markEligibilityPassed(String studentId, Collection<String> categories) {
        if (studentId != null && !studentId.trim().isEmpty() && categories != null && !categories.isEmpty()) {
            ELIGIBLE_CATEGORIES_BY_STUDENT.put(studentId.trim(),
                Collections.unmodifiableSet(new HashSet<>(categories)));
        }
    }

    public static void markEligibilityPassed(String studentId, Collection<String> categories,
            String cgpa, String familyIncome, String monthlyBills, int totalFamilyMembers, boolean orphan) {
        if (studentId == null || studentId.trim().isEmpty() || categories == null || categories.isEmpty()) return;
        String key = studentId.trim();
        ELIGIBLE_CATEGORIES_BY_STUDENT.put(key, Collections.unmodifiableSet(new HashSet<>(categories)));
        ELIGIBILITY_BY_STUDENT.put(key, new EligibilitySnapshot(cgpa, familyIncome, monthlyBills,
            totalFamilyMembers, orphan));
    }

    public static EligibilitySnapshot getEligibilitySnapshot(String studentId) {
        return studentId == null ? null : ELIGIBILITY_BY_STUDENT.get(studentId.trim());
    }

    public static boolean hasPassedEligibility(String studentId) {
        return !getEligibleCategories(studentId).isEmpty();
    }

    public static Set<String> getEligibleCategories(String studentId) {
        if (studentId == null) return Collections.emptySet();
        return ELIGIBLE_CATEGORIES_BY_STUDENT.getOrDefault(studentId.trim(), Collections.emptySet());
    }

    public static void clearEligibilityCheck(String studentId) {
        if (studentId != null) {
            ELIGIBLE_CATEGORIES_BY_STUDENT.remove(studentId.trim());
            ELIGIBILITY_BY_STUDENT.remove(studentId.trim());
        }
    }

    public static void clearEligibilityChecks() {
        ELIGIBLE_CATEGORIES_BY_STUDENT.clear();
        ELIGIBILITY_BY_STUDENT.clear();
    }

    public static final class EligibilitySnapshot {
        public final String cgpa;
        public final String familyIncome;
        public final String monthlyBills;
        public final int totalFamilyMembers;
        public final boolean orphan;

        private EligibilitySnapshot(String cgpa, String familyIncome, String monthlyBills,
                int totalFamilyMembers, boolean orphan) {
            this.cgpa = cgpa == null ? "" : cgpa.trim();
            this.familyIncome = familyIncome == null ? "" : familyIncome.trim();
            this.monthlyBills = monthlyBills == null ? "" : monthlyBills.trim();
            this.totalFamilyMembers = totalFamilyMembers;
            this.orphan = orphan;
        }
    }

    public static final class User {
        public final int userId;
        public final String name;
        public final String email;
        public final String role;
        public final String studentId;

        public User(int userId, String name, String email, String role, String studentId) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.role = role;
            this.studentId = studentId == null ? "" : studentId;
        }
    }
}
