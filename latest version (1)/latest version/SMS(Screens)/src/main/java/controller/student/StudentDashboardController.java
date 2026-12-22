package controller.student;

import view.auth.Login;
import view.shared.DashboardFrame;
import view.student.CheckEligibility;
import view.student.SubmitApplicationFrame;
import view.student.TrackApplicationFrame;
import view.student.RequestFeedbackFrame;
import view.student.ViewAvailableScholarshipsFrame;
import view.student.EligibilityRequiredFrame;
import view.student.ApplicationSubmittedFrame;
import model.domain.student.Application;
import model.repository.UserStore;
import model.repository.student.ScholarshipDataStore;
import javax.swing.JFrame;

/** Handles the buttons on the student dashboard. */
public class StudentDashboardController {
    public void goBack(DashboardFrame dashboard) {
        UserStore.currentUser = null;
        UserStore.clearEligibilityChecks();
        new Login();
        dashboard.dispose();
    }

    public void openOption(String option, DashboardFrame dashboard) {
        String studentId = UserStore.currentUser == null ? "" : UserStore.currentUser.studentId;
        openOption(option, dashboard, null, studentId);
    }

    /** Opens the selected student screen from the dashboard or any student sidebar. */
    public void openOption(String option, JFrame current, ScholarshipDataStore dataStore, String studentId) {
        if ("Log Out".equals(option)) {
            UserStore.currentUser = null;
            UserStore.clearEligibilityChecks();
            new Login();
            current.dispose();
            return;
        }
        if ("Dashboard".equals(option)) {
            if (!(current instanceof DashboardFrame)) new view.student.StudentDashboard();
            current.dispose();
            return;
        }

        if ("Submit Application".equals(option)) {
            ScholarshipDataStore store = dataStore == null ? ScholarshipDataStore.getInstance() : dataStore;
            java.util.Set<String> eligible = UserStore.getEligibleCategories(studentId);
            try {
                java.util.Set<String> alreadyApplied = new java.util.LinkedHashSet<>();
                java.util.List<Application> previousApplications = store.findApplicationsForStudent(studentId, null);
                for (Application app : previousApplications) {
                    if (!UserStore.hasPassedEligibility(studentId)) continue;
                    if (eligible.stream().anyMatch(category -> category.equalsIgnoreCase(app.getCategory()))) {
                        alreadyApplied.add(app.getCategory());
                    }
                }
                if (!previousApplications.isEmpty() && !UserStore.hasPassedEligibility(studentId)) {
                    new ApplicationSubmittedFrame(store, studentId);
                    current.dispose();
                    return;
                }
                java.util.List<String> remaining = eligible.stream()
                    .filter(category -> alreadyApplied.stream().noneMatch(category::equalsIgnoreCase))
                    .toList();
                if (!alreadyApplied.isEmpty() && remaining.isEmpty()) {
                    new ApplicationSubmittedFrame(store, studentId);
                    current.dispose();
                    return;
                }
                if (!alreadyApplied.isEmpty() && remaining.size() == 1) {
                    String applied = alreadyApplied.iterator().next();
                    String next = remaining.get(0);
                    int answer = javax.swing.JOptionPane.showConfirmDialog(current,
                        "You already applied for the " + applied + " scholarship. Would you like to apply in the "
                            + next + " category instead?",
                        "Choose another category", javax.swing.JOptionPane.YES_NO_OPTION,
                        javax.swing.JOptionPane.QUESTION_MESSAGE);
                    if (answer == javax.swing.JOptionPane.YES_OPTION) {
                        new SubmitApplicationFrame(store, studentId, next);
                    } else {
                        new ApplicationSubmittedFrame(store, studentId);
                    }
                    current.dispose();
                    return;
                }
            } catch (RuntimeException error) {
                javax.swing.JOptionPane.showMessageDialog(current,
                    "Could not check your previous applications in MySQL: " + error.getMessage(),
                    "Database connection", javax.swing.JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!UserStore.hasPassedEligibility(studentId)) {
                new EligibilityRequiredFrame(studentId);
                current.dispose();
                return;
            }
            new SubmitApplicationFrame(store, studentId);
            current.dispose();
            return;
        }
        if ("Track Application".equals(option)) {
            new TrackApplicationFrame(dataStore, studentId);
            current.dispose();
            return;
        }
        if ("Request Feedback".equals(option)) {
            new RequestFeedbackFrame(dataStore, studentId);
            current.dispose();
            return;
        }
        if ("View Feedback".equals(option)) {
            new RequestFeedbackFrame(dataStore, studentId, true);
            current.dispose();
            return;
        }
        if ("View Available Scholarships".equals(option)) {
            new ViewAvailableScholarshipsFrame(dataStore, studentId);
            current.dispose();
            return;
        }
        if ("Check Eligibility Criteria".equals(option) || "Check Eligibility".equals(option)) {
            new CheckEligibility();
            current.dispose();
            return;
        }

        if (current instanceof DashboardFrame) {
            ((DashboardFrame) current).showMessage(option + " will be connected when its screen is ready.");
        }
    }
}

