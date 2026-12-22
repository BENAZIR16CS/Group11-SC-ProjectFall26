package model.domain.committee;

/** One document uploaded with a student's scholarship application. */
public class SupportingDocumentDomain {
    // Holds a submitted file's display name and the committee member's review status.
    private String documentType = "";
    private String fileName = "";
    private String reviewStatus = "Not Reviewed";

    public SupportingDocumentDomain(String documentType, String fileName) {
        this.documentType = clean(documentType);
        this.fileName = clean(fileName);
    }
    public String getDocumentType() { return documentType; }
    public String getFileName() { return fileName; }
    public void setFileName(String value) { fileName = clean(value); }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String value) { reviewStatus = clean(value); }
    private String clean(String value) { return value == null ? "" : value.trim(); }
}
