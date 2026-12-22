package controller.committee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.sql.SQLException;
import model.repository.committee.InterviewRepository;
import model.domain.committee.InterviewScheduleDomain;

/** Checks the interview window and allocates fixed 15-minute slots in list order. */
public class ScheduleInterviewsController {
    private final List<InterviewScheduleDomain> applicants = new ArrayList<>();
    private final InterviewRepository repository = new InterviewRepository();
    private final int committeeUserId;
    private List<LocalDateTime> proposedTimes = new ArrayList<>();
    private boolean scheduleConfirmed;
    private String databaseError = "";

    /** Prepares controller state; the View asks it to load data in a background worker. */
    public ScheduleInterviewsController() {
        this(0);
    }

    public ScheduleInterviewsController(int committeeUserId) {
        this.committeeUserId = committeeUserId;
    }

    /** Loads verified applicants without blocking screen construction. */
    public void loadApplicants() {
        databaseError = "";
        applicants.clear();
        proposedTimes.clear();
        scheduleConfirmed = false;
        try { applicants.addAll(repository.findVerifiedApplications()); }
        catch (SQLException error) { databaseError = readableDatabaseError(error); }
    }

    public List<InterviewScheduleDomain> getApplicants() { return Collections.unmodifiableList(applicants); }
    public List<LocalDateTime> getProposedTimes() { return Collections.unmodifiableList(proposedTimes); }
    public boolean isScheduleConfirmed() { return scheduleConfirmed; }
    public String getDatabaseError() { return databaseError; }

    /** Validates the window, then proposes one 15-minute time for each verified applicant. */
    public String confirmWindow(LocalDate date, LocalTime start, LocalTime end,
            boolean hasBreak, LocalTime breakStart, LocalTime breakEnd) {
        try {
            proposedTimes = InterviewScheduleDomain.allocateSlots(
                    date, start, end, hasBreak, breakStart, breakEnd, applicants.size());
        } catch (IllegalArgumentException invalidWindow) {
            return invalidWindow.getMessage();
        }
        scheduleConfirmed = true;
        return null;
    }

    /** Discards unsaved times so the committee member can choose a different window. */
    public void changeWindow() {
        proposedTimes.clear();
        scheduleConfirmed = false;
    }

    /** Saves all confirmed interview times, then updates the displayed domain objects. */
    public String saveSchedule() {
        if (!scheduleConfirmed) {
            return "Confirm a valid interview window before saving.";
        }
        String allocationError = InterviewScheduleDomain.validateSlotAllocation(applicants, proposedTimes);
        if (allocationError != null) return allocationError;
        try { repository.saveSchedule(applicants, proposedTimes, committeeUserId); }
        catch (SQLException error) { return readableDatabaseError(error); }
        for (int i = 0; i < applicants.size(); i++) applicants.get(i).scheduleAt(proposedTimes.get(i));
        return null;
    }

    private String readableDatabaseError(SQLException error) {
        return "Could not save/load interview schedule. Check that MySQL is running, the schema is imported, and the connection settings are correct. " + error.getMessage();
    }
}
