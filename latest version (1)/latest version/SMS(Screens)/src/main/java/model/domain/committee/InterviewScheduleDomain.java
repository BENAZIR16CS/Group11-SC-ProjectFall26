package model.domain.committee;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Stores the interview time assigned to one verified student application. */
public class InterviewScheduleDomain {
    private static final int SLOT_MINUTES = 15;
    private final ApplicationDomain application;
    private LocalDateTime interviewStart;
    private LocalDateTime interviewEnd;
    private String status = "Not Scheduled";
    private InterviewAssessmentDomain assessment;
    private int databaseInterviewId;

    public InterviewScheduleDomain(ApplicationDomain application) { this.application = application; }
    public ApplicationDomain getApplication() { return application; }
    public LocalDateTime getInterviewStart() { return interviewStart; }
    public LocalDateTime getInterviewEnd() { return interviewEnd; }
    public String getStatus() { return status; }
    public InterviewAssessmentDomain getAssessment() { return assessment; }
    public int getDatabaseInterviewId() { return databaseInterviewId; }
    public void setDatabaseInterviewId(int value) { databaseInterviewId = Math.max(0, value); }

    /** Restores a saved database slot and its status without creating a new schedule. */
    public void loadSavedSlot(LocalDateTime start, LocalDateTime end, String savedStatus) {
        interviewStart = start;
        interviewEnd = end;
        status = savedStatus == null ? "Scheduled" : savedStatus;
    }

    /** Compatibility helper for newly allocated fixed 15-minute slots. */
    public void loadSavedSlot(LocalDateTime start, String savedStatus) {
        loadSavedSlot(start, start == null ? null : start.plusMinutes(SLOT_MINUTES), savedStatus);
    }

    /** Saves an allocated slot and updates the application for later use cases. */
    public void scheduleAt(LocalDateTime start) {
        interviewStart = start;
        interviewEnd = start == null ? null : start.plusMinutes(SLOT_MINUTES);
        status = "Scheduled";
    }

    /** Marks a scheduled meeting as active so it cannot be launched a second time. */
    public void startInterview() {
        status = "In Progress";
    }

    /** Stores the assessment and sets the final status shown in the interview roster. */
    public void saveAssessment(InterviewAssessmentDomain value) {
        assessment = value;
        status = value.wasAttended() ? "Interview Taken" : "Absent / Not Joined";
    }

    public Double getAverageScore() {
        return assessment == null ? null : assessment.getAverageScore();
    }

    /** Validates a window and creates one sequential 15-minute slot per applicant. */
    public static List<LocalDateTime> allocateSlots(LocalDate date, LocalTime start, LocalTime end,
            boolean hasBreak, LocalTime breakStart, LocalTime breakEnd, int applicantCount) {
        if (date == null || start == null || end == null)
            throw new IllegalArgumentException("Choose the interview date and both window times.");
        if (date.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Interview date cannot be in the past.");
        if (!start.isBefore(end))
            throw new IllegalArgumentException("Window end must be later than window start.");
        if (applicantCount < 1)
            throw new IllegalArgumentException("There are no verified applicants waiting for an interview.");
        if (hasBreak) {
            if (breakStart == null || breakEnd == null)
                throw new IllegalArgumentException("Choose both break times.");
            if (!breakStart.isBefore(breakEnd))
                throw new IllegalArgumentException("Break end must be later than break start.");
            if (breakStart.isBefore(start) || breakEnd.isAfter(end))
                throw new IllegalArgumentException("The break must stay inside the interview window.");
        }

        List<LocalDateTime> allocatedTimes = new ArrayList<>();
        LocalTime nextSlot = start;
        for (int i = 0; i < applicantCount; i++) {
            // Move the next slot past the break if a full slot would overlap it.
            if (hasBreak && nextSlot.isBefore(breakEnd)
                    && nextSlot.plusMinutes(SLOT_MINUTES).isAfter(breakStart)) {
                nextSlot = breakEnd;
            }
            if (nextSlot.plusMinutes(SLOT_MINUTES).isAfter(end)) {
                throw new IllegalArgumentException("This window does not have enough 15-minute slots for all verified applicants. Extend it or shorten the break.");
            }
            allocatedTimes.add(LocalDateTime.of(date, nextSlot));
            nextSlot = nextSlot.plusMinutes(SLOT_MINUTES);
        }
        return allocatedTimes;
    }

    /** Protects the scheduling workflow before the Controller calls the Repository. */
    public static String validateSlotAllocation(List<InterviewScheduleDomain> applicants,
            List<LocalDateTime> times) {
        if (applicants == null || times == null || applicants.size() != times.size())
            return "Each verified applicant must have one interview time.";
        for (int i = 0; i < applicants.size(); i++) {
            if (applicants.get(i) == null || applicants.get(i).getApplication() == null || times.get(i) == null)
                return "Every verified applicant must have a valid interview time.";
        }
        return null;
    }
}
