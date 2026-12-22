package controller.committee;

import view.committee.AdvertiseScholarshipView;
import model.domain.committee.ScholarshipAdvertisementDomain;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.sql.SQLException;
import model.repository.committee.ScholarshipAdvertisementRepository;
import model.repository.CatalogRepository;
import controller.shared.ValidationRules;

/** Controller: receives View input, checks it, and creates or updates domain objects. */
public class AdvertiseScholarshipController {
    private final AdvertiseScholarshipView view;
    private List<ScholarshipAdvertisementDomain> advertisements = Collections.emptyList();
    private final ScholarshipAdvertisementRepository repository = new ScholarshipAdvertisementRepository();
    private final CatalogRepository catalogs = new CatalogRepository();
    private final int committeeUserId;
    private List<String> categoryOptions = Collections.emptyList();
    private List<String> programOptions = Collections.emptyList();

    /** Keeps this screen connected to its View so errors and results can be shown there. */
    public AdvertiseScholarshipController(AdvertiseScholarshipView view) {
        this(view, 0);
    }

    public AdvertiseScholarshipController(AdvertiseScholarshipView view, int committeeUserId) {
        this.view = view;
        this.committeeUserId = committeeUserId;
        try {
            categoryOptions = catalogs.findScholarshipCategories();
            programOptions = catalogs.findProgramLevels();
            view.setCatalogOptions(categoryOptions, programOptions);
        } catch (SQLException error) {
            view.setCatalogOptions(Collections.emptyList(), Collections.emptyList());
            view.showStatus(databaseError(error), false);
        }
        refreshList();
    }

    /** Runs all checks before changing or adding any saved advertisement. */
    public void saveFromView() {
        view.clearMessages();
        ScholarshipAdvertisementDomain formData = collectFormData();
        String error = validate(formData);
        if (error != null) {
            view.showStatus(error, false);
            return;
        }

        try {
            repository.save(formData, view.getEditingId(), committeeUserId);
        } catch (SQLException databaseFailure) {
            view.showStatus(databaseError(databaseFailure), false);
            return;
        }
        view.resetForm();
        boolean refreshed = refreshList();
        view.showStatus(refreshed
            ? "Saved. The scholarship advertisement is in the list below."
            : "Saved, but the advertisement list could not refresh. Please refresh the screen.", refreshed);
    }

    /** Reads screen values and places them into a plain data object. */
    private ScholarshipAdvertisementDomain collectFormData() {
        return new ScholarshipAdvertisementDomain(
            view.getTitleValue(), view.getCategoryValue(), view.getProgramValue(),
            view.getDetailsValue(), view.getPosterPathValue(), view.getOpensValue(), view.getDeadlineValue());
    }

    /** Keeps each validation rule named and easy to find. */
    /** Checks each field in form order and returns the first useful error message. */
    private String validate(ScholarshipAdvertisementDomain form) {
        if (isBlank(form.getTitle())) return fieldError("title", "Enter a scholarship title.");
        if (form.getTitle().length() > 100) return fieldError("title", "Title must be 100 characters or fewer.");
        if (form.getTitle().replaceAll("\\s+", "").matches("\\d+")) return fieldError("title", "Title cannot contain only numbers. Add words to describe the scholarship.");
        if (!validCategory(form.getCategory())) return fieldError("category", "Choose a scholarship category.");
        if (!validProgram(form.getEligibleProgram())) return fieldError("program", "Choose an eligible program.");
        if (isBlank(form.getDetails())) return fieldError("details", "Enter scholarship details.");
        if (form.getDetails().length() < 10) return fieldError("details", "Add more details (at least 10 characters).");
        String posterError = checkPoster(form.getPosterPath());
        if (posterError != null) return fieldError("poster", posterError);
        if (form.getApplicationOpens() == null || form.getApplicationDeadline() == null) return fieldError("deadline", "Choose both application dates and times.");
        if (form.getApplicationOpens().isBefore(LocalDateTime.now())) return fieldError("deadline", "Application opening date and time cannot be in the past.");
        if (!form.getApplicationDeadline().isAfter(form.getApplicationOpens())) return fieldError("deadline", "Deadline must be after the opening date and time.");
        return null;
    }

    private String fieldError(String field, String message) {
        view.showFieldError(field, message);
        return message;
    }

    private boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }
    private boolean validCategory(String value) { return value != null && categoryOptions.contains(value); }
    private boolean validProgram(String value) { return value != null && programOptions.contains(value); }

    private String checkPoster(String path) {
        if (isBlank(path)) return "Browse and choose a poster before posting.";
        return ValidationRules.posterError(path);
    }

    /** Loads the selected table row back into the form for editing. */
    public void loadSelectedForEdit() {
        ScholarshipAdvertisementDomain selected = view.getSelectedAdvertisement();
        if (selected == null) {
            view.showStatus("Select an advertisement from the list before editing.", false);
            return;
        }
        view.loadAdvertisementForEdit(selected);
        view.showStatus("Edit the fields, then choose Save Changes.", true);
    }

    /** Ends a selected advertisement and removes it from the student-facing catalogue. */
    public void removeSelectedAdvertisement() {
        ScholarshipAdvertisementDomain selected = view.getSelectedAdvertisement();
        if (selected == null) {
            view.showStatus("Select an advertisement from the list before removing it.", false);
            return;
        }
        if (!view.confirmRemoveAdvertisement(selected.getTitle())) return;
        try {
            boolean historyKept = repository.removeAdvertisement(selected.getAdvertisementId());
            view.resetForm();
            boolean refreshed = refreshList();
            view.showStatus(!refreshed
                ? "Advertisement removed, but the list could not refresh. Please reopen or refresh the screen."
                : historyKept
                    ? "Advertisement removed from the student portal. Existing applications and their history were kept."
                    : "Advertisement removed from the student portal.", refreshed);
        } catch (SQLException error) {
            view.showStatus(databaseError(error), false);
        }
    }

    /** Clears the form without changing any advertisement already in the list. */
    public void clearForm() {
        view.clearForm();
        view.showStatus("Form cleared.", true);
    }

    /** Rechecks deadlines so expired advertisements no longer show as active. */
    public void refreshStatuses() {
        refreshExpiredAdvertisements();
        refreshList();
    }

    private boolean refreshList() {
        try {
            advertisements = repository.findAll();
            refreshExpiredAdvertisements();
            view.setAdvertisements(Collections.unmodifiableList(advertisements));
            return true;
        } catch (SQLException error) {
            advertisements = Collections.emptyList();
            view.setAdvertisements(advertisements);
            view.showStatus(databaseError(error), false);
            return false;
        }
    }

    private void refreshExpiredAdvertisements() {
        LocalDateTime now = LocalDateTime.now();
        for (ScholarshipAdvertisementDomain ad : advertisements) {
            if (!now.isBefore(ad.getApplicationDeadline())) ad.setActive(false);
        }
    }

    private String databaseError(SQLException error) {
        return "Database could not save/load the advertisement. Check that MySQL is running, the schema is imported, and the connection settings are correct. "
                + error.getMessage();
    }
}
