package view.student;

import controller.student.StudentDashboardController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JScrollPane;
import model.domain.student.Application;
import model.domain.student.Document;
import model.repository.student.ScholarshipDataStore;
import view.shared.Sidebar;
import view.shared.Theme;

/** Shown when a student has already submitted an application in the available category. */
public final class ApplicationSubmittedFrame extends JFrame {
    private final String studentId;
    private final ScholarshipDataStore store;
    private List<Application> applications;

    public ApplicationSubmittedFrame(ScholarshipDataStore store, String studentId) {
        this(store, studentId, false);
    }

    public ApplicationSubmittedFrame(ScholarshipDataStore store, String studentId, boolean justSubmitted) {
        this.store = store == null ? ScholarshipDataStore.getInstance() : store;
        this.studentId = studentId == null ? "" : studentId.trim();
        Theme.setupFrame(this, "Application Already Submitted");
        add(Theme.systemHeader(() -> openDashboard()), BorderLayout.NORTH);
        add(Sidebar.create(true, "Submit Application", item ->
            new StudentDashboardController().openOption(item, this, this.store, this.studentId)), BorderLayout.WEST);

        JPanel page = new JPanel(new java.awt.GridBagLayout());
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));
        JPanel card = new view.shared.RoundedPanel(new BorderLayout(0, 16), Color.WHITE,
            Theme.BORDER_CLR, 16, new java.awt.Insets(26, 30, 26, 30));
        card.setPreferredSize(new Dimension(680, 330));

        JLabel title = new JLabel("Your application has been submitted");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        javax.swing.JTextArea message = new javax.swing.JTextArea(3, 46);
        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        message.setOpaque(false);
        message.setEditable(false);
        message.setFocusable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setBorder(BorderFactory.createEmptyBorder());
        JPanel heading = new JPanel(new BorderLayout(0, 10));
        heading.setOpaque(false);
        heading.add(title, BorderLayout.NORTH);
        heading.add(message, BorderLayout.CENTER);
        card.add(heading, BorderLayout.NORTH);

        JButton viewButton = new JButton("View submitted application");
        Theme.styleButton(viewButton);
        viewButton.addActionListener(event -> showSubmittedApplications());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER));
        actions.setOpaque(false);
        actions.add(viewButton);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card);
        add(page, BorderLayout.CENTER);

        try {
            applications = this.store.findApplicationsForStudent(this.studentId, null);
            if (applications.isEmpty()) {
                message.setText("No submitted application is currently recorded for your account.");
                viewButton.setEnabled(false);
            } else {
                java.util.Map<String, String> submittedByCategory = new java.util.LinkedHashMap<>();
                for (Application application : applications) {
                    submittedByCategory.putIfAbsent(application.getCategory(), application.getScholarshipName());
                }
                StringBuilder applied = new StringBuilder("You have already applied for ");
                submittedByCategory.forEach((category, scholarship) -> {
                    if (applied.charAt(applied.length() - 1) != ' ') applied.append("; ");
                    applied.append(scholarship).append(" (").append(category).append(")");
                });
                applied.append(". You cannot submit another application in a category you have already used.");
                message.setText((justSubmitted ? "Your application was submitted successfully. " : "")
                    + applied.toString());
            }
        } catch (RuntimeException error) {
            message.setText("We could not load your submitted application from MySQL. Please check the database connection and try again.");
            viewButton.setEnabled(false);
        }
        setVisible(true);
    }

    private void showSubmittedApplications() {
        if (applications == null || applications.isEmpty()) return;
        String[] options = applications.stream().map(app -> app.getApplicationNumber() + " · "
            + app.getScholarshipName() + " · " + app.getCategory()).toArray(String[]::new);
        Object choice = JOptionPane.showInputDialog(this, "Choose an application to view:",
            "Submitted applications", JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice == null) return;
        int index = java.util.Arrays.asList(options).indexOf(choice.toString());
        if (index < 0) return;
        Application app = applications.get(index);
        JTextArea details = new JTextArea(formatDetails(app));
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(Theme.INPUT_FONT);
        details.setMargin(new java.awt.Insets(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(details);
        scroll.setPreferredSize(new Dimension(600, 460));
        JOptionPane.showMessageDialog(this, scroll, "Submitted application", JOptionPane.INFORMATION_MESSAGE);
    }

    private String formatDetails(Application app) {
        StringBuilder text = new StringBuilder();
        detail(text, "Application ID", app.getApplicationNumber());
        detail(text, "Scholarship", app.getScholarshipName());
        detail(text, "Category", app.getCategory());
        detail(text, "Status", app.getStatus());
        detail(text, "Submitted", app.getSubmissionDate());
        detail(text, "Student name", app.getStudentName());
        detail(text, "Registration number", app.getStudentId());
        detail(text, "University email", app.getEmail());
        detail(text, "Department", app.getDepartment());
        detail(text, "Program", app.getProgram());
        detail(text, "CGPA", app.getCgpa());
        detail(text, "Family income", app.getFamilyIncome());
        detail(text, "Monthly bills", app.getMonthlyBills());
        detail(text, "Total family members", app.getTotalFamilyMembers() <= 0 ? "Not provided" : String.valueOf(app.getTotalFamilyMembers()));
        detail(text, "Siblings", app.getSiblingCount());
        detail(text, "Academic awards", app.getAwards());
        detail(text, "Skills / projects", app.getSkills());
        detail(text, "Applicant statement", app.getStatement());
        text.append("\nSupporting documents\n");
        if (app.getDocuments().isEmpty()) text.append("Not recorded\n");
        for (Document doc : app.getDocuments()) detail(text, doc.getDocumentType(), doc.getFileName());
        return text.toString();
    }

    private static void detail(StringBuilder text, String label, String value) {
        text.append(label).append(": ").append(value == null || value.isBlank() ? "Not provided" : value.trim()).append('\n');
    }

    private void openDashboard() {
        new StudentDashboard();
        dispose();
    }
}
