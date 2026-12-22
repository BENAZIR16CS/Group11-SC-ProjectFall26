package sms.advertise;

import sms.domain.ScholarshipAdvertisementDomain;
import java.io.File;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.sql.SQLException;
import sms.database.ScholarshipAdvertisementRepository;

/** Controller: receives View input, checks it, and creates or updates domain objects. */
public class AdvertiseScholarshipController {
    private final AdvertiseScholarshipView view;
    private List<ScholarshipAdvertisementDomain> advertisements = Collections.emptyList();
    private final ScholarshipAdvertisementRepository repository = new ScholarshipAdvertisementRepository();

    /** Keeps this screen connected to its View so errors and results can be shown there. */
    public AdvertiseScholarshipController(AdvertiseScholarshipView view) {
        this.view = view;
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
            repository.save(formData, view.getEditingId());
            refreshList();
        } catch (SQLException databaseFailure) {
            view.showStatus(databaseError(databaseFailure), false);
            return;
        }
        view.clearForm();
        view.showStatus("Saved. The scholarship advertisement is in the list below.", true);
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
        if (!validCategory(form.getCategory())) return "Choose a valid scholarship category.";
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
    private boolean validCategory(String value) { return "Need Based".equals(value) || "Merit Based".equals(value); }
    private boolean validProgram(String value) {
        return "BS".equals(value) || "MS/MPhil".equals(value) || "Associate Degree".equals(value) || "PhD".equals(value);
    }

    private String checkPoster(String path) {
        if (isBlank(path)) return "Browse and choose a poster before posting.";
        File poster = new File(path);
        if (!poster.isFile() || !poster.canRead()) return "The selected poster cannot be read. Choose another file.";
        String lowerName = poster.getName().toLowerCase(java.util.Locale.ROOT);
        boolean supported = lowerName.endsWith(".pdf") || lowerName.endsWith(".png") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg");
        return supported ? null : "Poster format must be PDF, PNG, JPG, or JPEG.";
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

    private void refreshList() {
        try {
            advertisements = repository.findAll();
            refreshExpiredAdvertisements();
            view.setAdvertisements(Collections.unmodifiableList(advertisements));
        } catch (SQLException error) {
            advertisements = Collections.emptyList();
            view.setAdvertisements(advertisements);
            view.showStatus(databaseError(error), false);
        }
    }

    private void refreshExpiredAdvertisements() {
        LocalDateTime now = LocalDateTime.now();
        for (ScholarshipAdvertisementDomain ad : advertisements) {
            if (!now.isBefore(ad.getApplicationDeadline())) ad.setActive(false);
        }
    }

    private String databaseError(SQLException error) {
        return "Database could not save/load the advertisement. Check XAMPP, schema import, and settings. "
                + error.getMessage();
    }
}
