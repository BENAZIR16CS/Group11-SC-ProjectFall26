package model.domain.student;
// Shared Domain Class: Document (Maps 1-to-1 to Document relational table)
// PK: documentId | FK: applicationId -> Application(applicationId)
// Holds Document state and domain behavior (format validation lives in Controllers).
public class Document {

    private int documentId;
    private int applicationId;
    private String documentType;
    private String fileName;
    private String fileFormat; // PDF, DOCX, or Missing
    private boolean uploaded;
    private boolean verified;

    public Document(
        int documentId,
        int applicationId,
        String documentType,
        String fileName,
        boolean uploaded,
        boolean verified
    ) {
        this.documentId = documentId;
        this.applicationId = applicationId;
        this.documentType = documentType == null ? "" : documentType.trim();
        this.fileName = fileName == null ? "" : fileName.trim();
        this.uploaded = uploaded;
        this.verified = verified;
        this.fileFormat = detectFormat(this.fileName, uploaded);
    }

    private String detectFormat(String name, boolean isUploaded) {
        if (!isUploaded || name.isEmpty()) {
            return "Missing";
        }
        String lower = name.toLowerCase();
        if (lower.endsWith(".pdf")) return "PDF";
        if (lower.endsWith(".docx")) return "DOCX";
        return "Unsupported";
    }

    // Domain functionality: marks uploaded document as verified
    public void markVerified() {
        if (uploaded) {
            this.verified = true;
        }
    }

    // Domain functionality: formats document status for review display
    public String getDisplaySummary(boolean required) {
        if (uploaded) {
            return fileName + " (" + fileFormat + ")";
        }
        return required ? "MISSING" : "Not required (Merit Based)";
    }

    public int getDocumentId() { return documentId; }
    public int getApplicationId() { return applicationId; }
    public String getDocumentType() { return documentType; }
    public String getFileName() { return fileName; }
    public String getFileFormat() { return fileFormat; }
    public boolean isUploaded() { return uploaded; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
}

