package controller.committee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import model.domain.committee.ApplicationDomain;
import model.domain.committee.InterviewAssessmentDomain;
import model.domain.committee.InterviewScheduleDomain;
import java.sql.SQLException;
import model.repository.committee.InterviewRepository;

/** Applies interview checks, updates statuses, and prepares a top-score selection preview. */
public class ConductInterviewsController {
    private final List<InterviewScheduleDomain> interviews = new ArrayList<>();
    private final InterviewRepository repository = new InterviewRepository();
    private final int committeeUserId;
    private String databaseError = "";

    /** Loads scheduled interviews and saved assessments from the shared database. */
    public ConductInterviewsController() {
        this(0);
    }

    public ConductInterviewsController(int committeeUserId) {
        this.committeeUserId = committeeUserId;
        try { interviews.addAll(repository.findInterviewsToConduct()); }
        catch (SQLException error) { databaseError = readableDatabaseError(error); }
    }

    public String getDatabaseError() { return databaseError; }

    public List<InterviewScheduleDomain> getInterviews() {
        return Collections.unmodifiableList(interviews);
    }

    /** Allows launch only during the time window currently saved in MySQL. */
    public String startInterview(InterviewScheduleDomain interview) {
        if (interview == null || !interviews.contains(interview)) return "Select an interview from the list first.";
        if (!"Scheduled".equals(interview.getStatus())) return "This interview is no longer available to launch.";
        try { repository.startInterviewIfWindowOpen(interview); }
        catch (SQLException error) { return interviewErrorMessage(error); }
        interview.startInterview();
        return null;
    }

    /** If a meeting window closes without ending, return it to Scheduled for another attempt. */
    public void cancelInterview(InterviewScheduleDomain interview) {
        if (interview != null && interviews.contains(interview) && "In Progress".equals(interview.getStatus())) {
            try { repository.updateInterviewStatus(interview, "Scheduled", "In Progress"); }
            catch (SQLException error) { databaseError = readableDatabaseError(error); return; }
            interview.scheduleAt(interview.getInterviewStart());
        }
    }

    /** Checks the assessment, then records its scores and final attendance status. */
    public String saveAssessment(InterviewScheduleDomain interview, boolean attended,
            int[] scores, String notes, String studentRemarks) {
        if (interview == null || !interviews.contains(interview)) return "Select an interview first.";
        if (!"In Progress".equals(interview.getStatus())) return "Launch the scheduled interview before saving its assessment.";
        try {
            InterviewAssessmentDomain assessment = new InterviewAssessmentDomain(attended, scores, notes);
            repository.saveAssessment(interview, assessment, committeeUserId, studentRemarks);
            interview.saveAssessment(assessment);
            return null;
        } catch (IllegalArgumentException error) {
            return error.getMessage();
        } catch (SQLException error) {
            return interviewErrorMessage(error);
        }
    }

    public int count(String status) {
        int total = 0;
        for (InterviewScheduleDomain interview : interviews) {
            if (status.equals(interview.getStatus())) total++;
        }
        return total;
    }

    public boolean allAssessed() {
        for (InterviewScheduleDomain interview : interviews) {
            if ("Scheduled".equals(interview.getStatus()) || "In Progress".equals(interview.getStatus())) return false;
        }
        return !interviews.isEmpty();
    }

    /** Applies search/status filters and only ranks top scores after every interview is assessed. */
    public List<InterviewScheduleDomain> getVisibleInterviews(String search, String status, int topCount) {
        List<InterviewScheduleDomain> rows = new ArrayList<>(interviews);
        if (allAssessed() && topCount > 0) {
            rows.removeIf(item -> !"Interview Taken".equals(item.getStatus()));
            rows.sort(Comparator.comparing(InterviewScheduleDomain::getAverageScore).reversed());
            if (rows.size() > topCount) rows = new ArrayList<>(rows.subList(0, topCount));
        } else {
            rows.sort(Comparator.comparing(InterviewScheduleDomain::getInterviewStart,
                    Comparator.nullsLast(Comparator.naturalOrder())));
        }

        String query = search == null ? "" : search.trim().toLowerCase();
        List<InterviewScheduleDomain> visible = new ArrayList<>();
        for (InterviewScheduleDomain item : rows) {
            ApplicationDomain application = item.getApplication();
            String studentName = application.getStudent().getFullName().toLowerCase();
            String applicationNumber = application.getApplicationNumber().toLowerCase();
            boolean matchesSearch = query.isEmpty() || studentName.contains(query) || applicationNumber.contains(query);
            boolean matchesStatus = "All statuses".equals(status) || status.equals(item.getStatus());
            if (matchesSearch && matchesStatus) visible.add(item);
        }
        return visible;
    }

    /** Saves the final outcome for every applicant after ranking the attended interviews. */
    public String prepareSelectionNotice(int topCount) {
        if (!allAssessed()) return "Complete every scheduled interview before preparing selection notices.";
        if (topCount < 1) return "Choose how many top-scoring students to select using Filter Top Scores.";
        List<InterviewScheduleDomain> eligible = new ArrayList<>();
        for (InterviewScheduleDomain interview : interviews) {
            if ("Interview Taken".equals(interview.getStatus())) eligible.add(interview);
        }
        eligible.removeIf(item -> item.getAverageScore() == null);
        eligible.sort(Comparator.comparing(InterviewScheduleDomain::getAverageScore).reversed()
            .thenComparingInt(item -> item.getApplication().getApplicationId()));
        java.util.Set<String> rankedStudents = new java.util.HashSet<>();
        eligible.removeIf(item -> !rankedStudents.add(item.getApplication().getStudent().getRegistrationNumber()));
        int selectedCount = Math.min(topCount, eligible.size());
        int notSelectedCount = interviews.size() - selectedCount;
        try {
            repository.saveFinalSelection(eligible, selectedCount, interviews, committeeUserId);
            return "Final decisions saved to the database for " + interviews.size() + " applicants. "
                    + "Results are available in student feedback (" + selectedCount
                    + " selected, " + notSelectedCount + " not selected).";
        } catch (SQLException error) {
            return readableDatabaseError(error);
        }
    }

    private String readableDatabaseError(SQLException error) {
        return "Could not save/load interview data. Check that MySQL is running, the schema is imported, and the connection settings are correct. " + error.getMessage();
    }

    private String interviewErrorMessage(SQLException error) {
        String message = error.getMessage();
        if (message != null && (message.startsWith("This interview")
                || message.startsWith("The scheduled interview")
                || message.startsWith("Assessment cannot"))) return message;
        return readableDatabaseError(error);
    }
}
