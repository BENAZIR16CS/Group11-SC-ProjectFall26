package model.domain.committee;

import java.time.LocalDateTime;

/** Data for one scholarship advertisement. This class contains no screen controls. */
public class ScholarshipAdvertisementDomain {
    private String advertisementId = "";
    private String title = "";
    private String category = "Need Based";
    private String eligibleProgram = "BS";
    private String details = "";
    private String posterPath = "";
    private LocalDateTime applicationOpens;
    private LocalDateTime applicationDeadline;
    private boolean active = true;

    public ScholarshipAdvertisementDomain() { }

    public ScholarshipAdvertisementDomain(String title, String category, String program,
            String details, String posterPath, LocalDateTime opens, LocalDateTime deadline) {
        setTitle(title); setCategory(category); setEligibleProgram(program); setDetails(details);
        setPosterPath(posterPath); setApplicationOpens(opens); setApplicationDeadline(deadline);
    }

    public String getAdvertisementId() { return advertisementId; }
    public void setAdvertisementId(String value) { advertisementId = clean(value); }
    public String getTitle() { return title; }
    public void setTitle(String value) { title = clean(value); }
    public String getCategory() { return category; }
    public void setCategory(String value) { category = clean(value); }
    public String getEligibleProgram() { return eligibleProgram; }
    public void setEligibleProgram(String value) { eligibleProgram = clean(value); }
    public String getDetails() { return details; }
    public void setDetails(String value) { details = clean(value); }
    public String getPosterPath() { return posterPath; }
    public void setPosterPath(String value) { posterPath = clean(value); }
    public LocalDateTime getApplicationOpens() { return applicationOpens; }
    public void setApplicationOpens(LocalDateTime value) { applicationOpens = value; }
    public LocalDateTime getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDateTime value) { applicationDeadline = value; }
    public boolean isActive() { return active; }
    public void setActive(boolean value) { active = value; }

    /** Makes an independent copy so the view cannot change a saved record accidentally. */
    public ScholarshipAdvertisementDomain copy() {
        ScholarshipAdvertisementDomain copy = new ScholarshipAdvertisementDomain(title, category, eligibleProgram,
            details, posterPath, applicationOpens, applicationDeadline);
        copy.setAdvertisementId(advertisementId);
        copy.setActive(active);
        return copy;
    }

    private String clean(String value) { return value == null ? "" : value.trim(); }
}
