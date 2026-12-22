package view.student;

import controller.student.*;
import model.domain.student.*;
import model.repository.student.ScholarshipDataStore;
import model.repository.UserStore;
import view.shared.Sidebar;
import view.shared.Theme;
import view.shared.PlaceholderTextArea;
import view.shared.PlaceholderTextField;
import javax.swing.*;                       // Provides GUI components like JFrame, JTextField, JButton, JComboBox
import java.awt.*;                          // Provides layouts, fonts, colors, and spacing
import java.io.File;                        // Reads selected file name from JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.border.Border;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// MVC View Class: SubmitApplicationFrame (Use Case 5: Submit Application / Apply for Scholarship)
// Delegates input validation, FR-18 file format checks, BR-04/BR-05 enforcement,
// and persistence to SubmitApplicationController and shared ScholarshipDataStore.
public class SubmitApplicationFrame extends JFrame {

    private static final Color NAVY = new Color(16, 42, 67);
    private static final Color BG_LIGHT = new Color(244, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(220, 227, 236);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color READONLY_BG = new Color(248, 250, 252);

    private static final Font HEADER_FONT = new Font("Arial", Font.BOLD, 22);
    private static final Font SECTION_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font SUBTITLE_FONT = new Font("Arial", Font.PLAIN, 13);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 12);
    private static final Font SMALL_FONT = new Font("Arial", Font.PLAIN, 12);
    private static final Font BUTTON_FONT = new Font("Arial", Font.BOLD, 12);

    private final ScholarshipDataStore dataStore;
    private final String loggedInStudentId;
    private final String preselectedCategory;
    private final SubmitApplicationController controller;

    private JTextField regNoField;
    private JTextField studentNameField;
    private JTextField emailField;
    private JTextField departmentField;
    private JComboBox<String> programCombo;
    private JTextField cgpaField;

    private JComboBox<Scholarship> scholarshipCombo;
    private List<Scholarship> availableScholarships;
    private Set<String> eligibleCategories;
    private boolean updatingScholarshipOptions;

    private JTextField marksheetPathField;
    private JTextField billsPathField;
    private JTextField incomeSlipPathField;
    private JTextField siblingFeeSlipPathField;
    private JComboBox<String> siblingCountCombo;
    private JTextArea awardsArea;
    private JTextArea skillsArea;
    private JPanel categoryDetailsPanel;
    private JPanel supportingDocumentsPanel;
    private JTextArea statementArea;

    private JLabel formErrorLabel;
    private JButton clearButton;
    private JButton submitButton;
    private final Map<String, JLabel> inlineErrorLabels = new HashMap<>();
    private final Map<String, JComponent> inlineErrorFields = new HashMap<>();
    private final Map<JComponent, Border> normalBorders = new IdentityHashMap<>();

    public SubmitApplicationFrame() {
        this(ScholarshipDataStore.getInstance(), "S-2026-014", -1, null);
    }

    public SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId) {
        this(dataStore, loggedInStudentId, -1, null);
    }

    public SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId, int preselectedScholarshipId) {
        this(dataStore, loggedInStudentId, preselectedScholarshipId, null);
    }

    public SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId, String preselectedCategory) {
        this(dataStore, loggedInStudentId, -1, preselectedCategory);
    }

    private SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId,
            int preselectedScholarshipId, String preselectedCategory) {
        this.dataStore = dataStore == null ? ScholarshipDataStore.getInstance() : dataStore;
        this.loggedInStudentId = (loggedInStudentId == null || loggedInStudentId.trim().isEmpty())
            ? "S-2026-014"
            : loggedInStudentId.trim();
        this.preselectedCategory = preselectedCategory;
        this.controller = new SubmitApplicationController(this.dataStore);

        setTitle("SMS - Submit Application");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(Theme.systemHeader(() -> {
            new StudentDashboard();
            dispose();
        }), BorderLayout.NORTH);
        add(Sidebar.create(true, "Submit Application", item -> new StudentDashboardController().openOption(item, this, this.dataStore, this.loggedInStudentId)), BorderLayout.WEST);

        // -------------------- RIGHT CONTENT AREA --------------------
        JPanel contentContainer = new JPanel(new BorderLayout());
        contentContainer.setBackground(BG_LIGHT);
        contentContainer.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JPanel titleGroup = new JPanel();
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.setOpaque(false);

        JLabel pageTitle = new JLabel("Submit Scholarship Application");
        pageTitle.setFont(HEADER_FONT);
        pageTitle.setForeground(TEXT_DARK);
        titleGroup.add(pageTitle);

        JLabel pageSubtitle = new JLabel(
            "Complete student details and attach PDF/DOCX evidence (5 MB per file, 20 MB total). PDF is preferred."
        );
        pageSubtitle.setFont(SUBTITLE_FONT);
        pageSubtitle.setForeground(TEXT_MUTED);
        titleGroup.add(pageSubtitle);
        headerPanel.add(titleGroup, BorderLayout.CENTER);

        formErrorLabel = new JLabel(" ");
        formErrorLabel.setFont(SMALL_FONT);
        formErrorLabel.setForeground(new Color(180, 35, 35));
        headerPanel.add(formErrorLabel, BorderLayout.SOUTH);

        contentContainer.add(headerPanel, BorderLayout.NORTH);

        JPanel formCard = new view.shared.RoundedPanel(new GridBagLayout(), CARD_BG,
            BORDER_GRAY, 16, new Insets(18, 22, 18, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        addSectionHeader(formCard, gbc, 0, "Academic Information");

        regNoField = new JTextField(18);
        Theme.styleText(regNoField);
        studentNameField = new PlaceholderTextField("Enter your full name");
        Theme.styleText(studentNameField);
        emailField = new JTextField(18);
        Theme.styleText(emailField);
        departmentField = new PlaceholderTextField("e.g., Computer Science");
        Theme.styleText(departmentField);
        programCombo = new JComboBox<>();
        Theme.styleCombo(programCombo);
        programCombo.addItem("Select program...");
        for (String program : controller.getProgramOptions()) programCombo.addItem(program);
        programCombo.addActionListener(e -> {
            if (scholarshipCombo != null) updateScholarshipOptions(null);
        });
        cgpaField = new PlaceholderTextField("Checked during eligibility");
        Theme.styleText(cgpaField);

        prefillStudentProfile();
        regNoField.setEditable(false);
        regNoField.setFocusable(false);
        regNoField.setToolTipText("Loaded from your logged-in student account and saved with the application.");
        cgpaField.setEditable(false);
        cgpaField.setBackground(READONLY_BG);
        cgpaField.setToolTipText("Carried forward from the eligibility check and saved with this application.");

        addTwoColumnRow(formCard, gbc, 1, "Registration No *:", withInlineError("registration", regNoField), "Student Name *:", withInlineError("name", studentNameField));
        addTwoColumnRow(formCard, gbc, 2, "University Email *:", withInlineError("email", emailField), "Department *:", withInlineError("department", departmentField));
        addTwoColumnRow(formCard, gbc, 3, "Enrolled Program *:", withInlineError("program", programCombo), "Current CGPA *:", withInlineError("cgpa", cgpaField));

        addSectionHeader(formCard, gbc, 4, "Scholarship Selection");

        availableScholarships = controller.getAdvertisedScholarships();
        eligibleCategories = UserStore.getEligibleCategories(this.loggedInStudentId);
        scholarshipCombo = new JComboBox<>();
        Theme.styleCombo(scholarshipCombo);
        scholarshipCombo.addItem(null);
        scholarshipCombo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == null) {
                    if (programCombo.getSelectedIndex() <= 0) {
                        label.setText("Choose your enrolled program first...");
                    } else if (eligibleCategories.isEmpty()) {
                        label.setText("Check eligibility to see matching scholarships...");
                    } else if (scholarshipCombo.getItemCount() > 1) {
                        label.setText("Select scholarship...");
                    } else {
                        label.setText("No open scholarships match this program and eligible category...");
                    }
                }
                return label;
            }
        });
        scholarshipCombo.setToolTipText("Only currently open advertisements matching your selected program and eligible category are listed.");
        addFullWidthRow(formCard, gbc, 5, "Scholarship *:", withInlineError("scholarship", scholarshipCombo));

        categoryDetailsPanel = new JPanel();
        categoryDetailsPanel.setOpaque(false);
        categoryDetailsPanel.setLayout(new BoxLayout(categoryDetailsPanel, BoxLayout.Y_AXIS));
        gbc.gridx = 0;
        gbc.gridy = 7;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        formCard.add(categoryDetailsPanel, gbc);

        addSectionHeader(formCard, gbc, 6, "Application Details");

        marksheetPathField = createReadOnlyField();
        billsPathField = createReadOnlyField();
        incomeSlipPathField = createReadOnlyField();
        siblingFeeSlipPathField = createReadOnlyField();
        siblingCountCombo = new JComboBox<>(new String[] {"Choose one", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10 or more"});
        Theme.styleCombo(siblingCountCombo);
        awardsArea = new PlaceholderTextArea(2, 36, "List academic awards or honors (optional).");
        styleTextArea(awardsArea);
        awardsArea.setLineWrap(true);
        awardsArea.setWrapStyleWord(true);
        skillsArea = new PlaceholderTextArea(2, 36, "List relevant skills, projects, or activities (optional).");
        styleTextArea(skillsArea);
        skillsArea.setLineWrap(true);
        skillsArea.setWrapStyleWord(true);

        JLabel statementLabel = new JLabel("Applicant Statement (optional):");
        statementLabel.setFont(LABEL_FONT);
        gbc.gridx = 0;
        gbc.gridy = 8;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formCard.add(statementLabel, gbc);

        statementArea = new PlaceholderTextArea(2, 36, "Briefly explain why you are applying (optional).");
        styleTextArea(statementArea);
        statementArea.setLineWrap(true);
        statementArea.setWrapStyleWord(true);
        JScrollPane statementScroll = new JScrollPane(statementArea);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        formCard.add(statementScroll, gbc);

        addSectionHeader(formCard, gbc, 9, "Supporting Documents  ·  PDF or DOCX, max 5 MB per file and 20 MB total");

        addFileUploadRow(formCard, gbc, 10, "Marksheets / Degree *:", marksheetPathField, "marksheet");

        supportingDocumentsPanel = new JPanel();
        supportingDocumentsPanel.setOpaque(false);
        supportingDocumentsPanel.setLayout(new BoxLayout(supportingDocumentsPanel, BoxLayout.Y_AXIS));
        gbc.gridx = 0;
        gbc.gridy = 11;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        formCard.add(supportingDocumentsPanel, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        buttonPanel.setOpaque(false);

        clearButton = new JButton("Cancel / Clear Form");
        clearButton.setFont(BUTTON_FONT);
        clearButton.setPreferredSize(new Dimension(160, 34));

        submitButton = new JButton("Submit Application");
        submitButton.setFont(BUTTON_FONT);
        submitButton.setBackground(NAVY);
        submitButton.setForeground(Color.WHITE);
        submitButton.setOpaque(true);
        submitButton.setFocusPainted(false);
        submitButton.setPreferredSize(new Dimension(165, 34));

        buttonPanel.add(clearButton);
        buttonPanel.add(submitButton);

        gbc.gridx = 0;
        gbc.gridy = 12;
        gbc.gridwidth = 4;
        formCard.add(buttonPanel, gbc);

        JScrollPane formScroll = new JScrollPane(formCard);
        formScroll.setBorder(null);
        contentContainer.add(formScroll, BorderLayout.CENTER);
        add(contentContainer, BorderLayout.CENTER);

        scholarshipCombo.addActionListener(e -> {
            if (!updatingScholarshipOptions) {
                clearInlineError("scholarship");
                updateCategorySpecificFields();
                updateSupportingDocuments();
            }
        });
        clearButton.addActionListener(e -> clearForm());
        submitButton.addActionListener(e -> submitApplication());

        updateScholarshipOptions(preselectedScholarshipId > 0 ? preselectedScholarshipId : null);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SubmitApplicationFrame());
    }

    private void prefillStudentProfile() {
        Student profile = controller.findStudentProfile(loggedInStudentId);
        if (profile != null) {
            regNoField.setText(profile.getStudentId());
            studentNameField.setText(profile.getFullName());
            emailField.setText(profile.getEmail());
            departmentField.setText(profile.getDepartmentName());
            // Program is chosen on this application; CGPA is carried from eligibility.
        } else {
            regNoField.setText(loggedInStudentId);
        }
        UserStore.EligibilitySnapshot snapshot = UserStore.getEligibilitySnapshot(loggedInStudentId);
        if (snapshot != null) cgpaField.setText(snapshot.cgpa);
    }

    private JTextField createReadOnlyField() {
        JTextField field = new JTextField(18);
        Theme.styleText(field);
        field.setEditable(false);
        field.setBackground(READONLY_BG);
        return field;
    }

    private void styleTextArea(JTextArea area) {
        area.setFont(Theme.INPUT_FONT);
        area.setMargin(new Insets(6, 10, 6, 10));
        area.setBorder(Theme.inputBorder());
    }

    private void addSectionHeader(JPanel panel, GridBagConstraints gbc, int row, String title) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        JLabel label = new JLabel(title);
        label.setFont(SECTION_FONT);
        label.setForeground(NAVY);
        label.setOpaque(true);
        label.setBackground(new Color(232, 241, 250));
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, new Color(52, 120, 176)),
            BorderFactory.createEmptyBorder(7, 10, 7, 8)
        ));
        panel.add(label, gbc);
    }

    private void addTwoColumnRow(
        JPanel panel, GridBagConstraints gbc, int row,
        String label1, JComponent field1,
        String label2, JComponent field2
    ) {
        gbc.gridwidth = 1;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.weightx = 0;
        JLabel l1 = new JLabel(label1);
        l1.setFont(LABEL_FONT);
        panel.add(l1, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.5;
        panel.add(field1, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        JLabel l2 = new JLabel(label2);
        l2.setFont(LABEL_FONT);
        panel.add(l2, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.5;
        panel.add(field2, gbc);
    }

    private void addFullWidthRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(LABEL_FONT);
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void addFileUploadRow(JPanel panel, GridBagConstraints gbc, int row, String labelText,
            JTextField pathField, String errorKey) {
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(LABEL_FONT);
        panel.add(label, gbc);

        JButton browseBtn = new JButton("Choose File (PDF/DOCX)");
        browseBtn.setFont(SMALL_FONT);
        browseBtn.addActionListener(e -> chooseDocumentFile(pathField));

        JPanel fileControls = new JPanel(new BorderLayout(8, 2));
        fileControls.setOpaque(false);
        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        inputRow.add(pathField, BorderLayout.CENTER);
        inputRow.add(browseBtn, BorderLayout.EAST);
        JLabel errorLabel = createInlineErrorLabel();
        inlineErrorLabels.put(errorKey, errorLabel);
        inlineErrorFields.put(errorKey, pathField);
        fileControls.add(inputRow, BorderLayout.CENTER);
        fileControls.add(errorLabel, BorderLayout.SOUTH);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        panel.add(fileControls, gbc);
    }

    private JComponent withInlineError(String key, JComponent field) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 1));
        wrapper.setOpaque(false);
        JLabel errorLabel = createInlineErrorLabel();
        inlineErrorLabels.put(key, errorLabel);
        inlineErrorFields.put(key, field);
        wrapper.add(field, BorderLayout.CENTER);
        wrapper.add(errorLabel, BorderLayout.SOUTH);
        return wrapper;
    }

    private JLabel createInlineErrorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(new Font("Arial", Font.PLAIN, 11));
        label.setForeground(new Color(180, 35, 35));
        return label;
    }

    private void showInlineValidationErrors(ValidationResult result) {
        Map<String, String> fieldMessages = new HashMap<>();
        List<String> generalMessages = new java.util.ArrayList<>();
        List<String> errors = result.getErrors();
        if (errors.isEmpty()) errors = java.util.Collections.singletonList(result.getMessage());

        for (String error : errors) {
            String key = validationKey(error);
            if (key == null) {
                generalMessages.add(cleanValidationMessage(error));
            } else {
                fieldMessages.merge(key, cleanValidationMessage(error), (first, next) -> first + " " + next);
            }
        }

        fieldMessages.forEach(this::setInlineError);
        formErrorLabel.setText(generalMessages.isEmpty()
            ? " " : String.join("  •  ", generalMessages));
    }

    private String validationKey(String error) {
        String value = error == null ? "" : error.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("registration no")) return "registration";
        if (value.contains("student name")) return "name";
        if (value.contains("email")) return "email";
        if (value.contains("department")) return "department";
        if (value.contains("cgpa") || value.contains("minimum cgpa")
                || value.contains("eligibility criteria not met")) return "cgpa";
        if (value.contains("program")) return "program";
        if (value.contains("scholarship")) return "scholarship";
        if (value.contains("eligibility check confirmation") || value.contains("confirm")) return "confirmation";
        if (value.contains("marksheet") || value.contains("degree")) return "marksheet";
        if (value.contains("sibling fee slip")) return "siblingslip";
        if (value.contains("number of siblings")) return "siblingcount";
        if (value.contains("utility bill") || value.contains("bills")) return "bills";
        if (value.contains("income slip") || value.contains("income")) return "income";
        return null;
    }

    private String cleanValidationMessage(String error) {
        if (error == null) return "Check this field.";
        return error.replaceAll("\\s*\\((?:BR|FR)-[^)]*\\)", "")
            .replace(" (Flow A)", "")
            .replace(" (Flow B)", "")
            .trim();
    }

    private void setInlineError(String key, String text) {
        JLabel label = inlineErrorLabels.get(key);
        JComponent field = inlineErrorFields.get(key);
        if (label == null || field == null) {
            formErrorLabel.setText(text);
            return;
        }
        label.setText(text);
        normalBorders.putIfAbsent(field, field.getBorder());
        field.setBorder(BorderFactory.createLineBorder(new Color(180, 35, 35), 2));
    }

    private void clearInlineError(String key) {
        JLabel label = inlineErrorLabels.get(key);
        JComponent field = inlineErrorFields.get(key);
        if (label != null) label.setText(" ");
        if (field != null) {
            Border original = normalBorders.remove(field);
            if (original != null) field.setBorder(original);
        }
    }

    private void clearInlineErrors() {
        for (Map.Entry<JComponent, Border> entry : normalBorders.entrySet()) {
            entry.getKey().setBorder(entry.getValue());
        }
        normalBorders.clear();
        inlineErrorLabels.values().forEach(label -> label.setText(" "));
        if (formErrorLabel != null) formErrorLabel.setText(" ");
    }

    private void chooseDocumentFile(JTextField targetField) {
        JFileChooser chooser = new JFileChooser();
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("PDF or DOCX (max 5 MB)", "pdf", "docx"));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            String errorKey = documentErrorKey(targetField);
            String lower = file.getName().toLowerCase(java.util.Locale.ROOT);
            if ((!lower.endsWith(".pdf") && !lower.endsWith(".docx")) || !file.isFile() || !file.canRead()) {
                setInlineError(errorKey, "Choose a readable PDF or DOCX file.");
                return;
            }
            if (file.length() > 5L * 1024 * 1024) {
                setInlineError(errorKey, "Each document must be 5 MB or smaller.");
                return;
            }
            targetField.setText(file.getName());
            targetField.putClientProperty("sms.selectedDocumentPath", file.getAbsolutePath());
            clearInlineError(errorKey);
        }
    }

    private String documentErrorKey(JTextField field) {
        if (field == marksheetPathField) return "marksheet";
        if (field == billsPathField) return "bills";
        if (field == incomeSlipPathField) return "income";
        return "siblingslip";
    }

    /** Keeps the UI short while sending the real file path to the Controller/Model. */
    private String selectedDocumentPath(JTextField field) {
        Object path = field.getClientProperty("sms.selectedDocumentPath");
        return path == null ? field.getText() : path.toString();
    }

    private void updateScholarshipOptions(Integer preselectedScholarshipId) {
        if (scholarshipCombo == null) return;
        updatingScholarshipOptions = true;
        scholarshipCombo.removeAllItems();
        scholarshipCombo.addItem(null);
        for (Scholarship scholarship : availableScholarships) {
            boolean eligibleCategory = eligibleCategories.stream()
                .anyMatch(category -> category.equalsIgnoreCase(scholarship.getCategory()));
            boolean requestedCategory = preselectedCategory == null
                || preselectedCategory.equalsIgnoreCase(scholarship.getCategory());
            String selectedProgram = programCombo.getSelectedIndex() <= 0
                ? "" : String.valueOf(programCombo.getSelectedItem()).trim();
            boolean matchingProgram = !selectedProgram.isEmpty()
                && scholarship.isApplicableForProgram(selectedProgram);
            if (eligibleCategory && requestedCategory && matchingProgram) {
                scholarshipCombo.addItem(scholarship);
            }
        }
        scholarshipCombo.setSelectedIndex(0);
        // Keep the placeholder selected so the student explicitly chooses the
        // scholarship from this database-backed list before submitting.
        updatingScholarshipOptions = false;
        clearInlineError("scholarship");
        updateCategorySpecificFields();
        updateSupportingDocuments();
    }

    private void updateCategorySpecificFields() {
        if (categoryDetailsPanel == null || siblingCountCombo == null) return;
        clearInlineError("siblingcount");
        categoryDetailsPanel.removeAll();
        Scholarship selected = (Scholarship) scholarshipCombo.getSelectedItem();
        String category = selected == null ? preselectedCategory : selected.getCategory();
        if ("Need Based".equalsIgnoreCase(category)) {
            JPanel needFields = new JPanel(new GridBagLayout());
            needFields.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(4, 8, 4, 8);
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            addSimpleCategoryRow(needFields, c, 0, "Number of siblings *:", withInlineError("siblingcount", siblingCountCombo));
            categoryDetailsPanel.add(needFields);
        } else if ("Merit Based".equalsIgnoreCase(category)) {
            JPanel meritFields = new JPanel(new GridBagLayout());
            meritFields.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(4, 8, 4, 8);
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            addSimpleCategoryRow(meritFields, c, 0, "Academic awards / honors (optional):", new JScrollPane(awardsArea));
            addSimpleCategoryRow(meritFields, c, 1, "Skills / projects (optional):", new JScrollPane(skillsArea));
            categoryDetailsPanel.add(meritFields);
        } else {
            JLabel prompt = new JLabel("Choose a scholarship to see the fields for that application.");
            prompt.setFont(SMALL_FONT);
            prompt.setForeground(TEXT_MUTED);
            categoryDetailsPanel.add(prompt);
        }
        categoryDetailsPanel.revalidate();
        categoryDetailsPanel.repaint();
    }

    private void updateSupportingDocuments() {
        if (supportingDocumentsPanel == null) return;
        clearInlineError("siblingslip");
        clearInlineError("bills");
        clearInlineError("income");
        supportingDocumentsPanel.removeAll();
        Scholarship selected = (Scholarship) scholarshipCombo.getSelectedItem();
        String category = selected == null ? preselectedCategory : selected.getCategory();
        if ("Need Based".equalsIgnoreCase(category)) {
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(3, 8, 3, 8);
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            JPanel needDocs = new JPanel(new GridBagLayout());
            needDocs.setOpaque(false);
            addSimpleCategoryRow(needDocs, c, 0, "Sibling fee slip (if siblings are listed):", withInlineError("siblingslip", fileControl(siblingFeeSlipPathField, "siblingslip")));
            addSimpleCategoryRow(needDocs, c, 1, "Utility bills *:", withInlineError("bills", fileControl(billsPathField, "bills")));
            addSimpleCategoryRow(needDocs, c, 2, "Income slip *:", withInlineError("income", fileControl(incomeSlipPathField, "income")));
            supportingDocumentsPanel.add(needDocs);
        }
        supportingDocumentsPanel.revalidate();
        supportingDocumentsPanel.repaint();
    }

    private void addSimpleCategoryRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(LABEL_FONT);
        panel.add(label, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(field, gbc);
    }

    private JComponent fileControl(JTextField pathField, String key) {
        JPanel wrapper = new JPanel(new BorderLayout(8, 2));
        wrapper.setOpaque(false);
        JButton browse = new JButton("Choose File (PDF/DOCX)");
        browse.setFont(SMALL_FONT);
        browse.addActionListener(event -> chooseDocumentFile(pathField));
        wrapper.add(pathField, BorderLayout.CENTER);
        wrapper.add(browse, BorderLayout.EAST);
        return wrapper;
    }

    private void submitApplication() {
        clearInlineErrors();
        Scholarship selectedScholarship = (Scholarship) scholarshipCombo.getSelectedItem();
        ValidationResult result = controller.submitApplication(
            loggedInStudentId,
            studentNameField.getText(),
            emailField.getText(),
            departmentField.getText(),
            (String) programCombo.getSelectedItem(),
            cgpaField.getText(),
            selectedScholarship == null ? "" : selectedScholarship.getCategory(),
            selectedScholarship,
            selectedDocumentPath(marksheetPathField),
            selectedDocumentPath(billsPathField),
            selectedDocumentPath(incomeSlipPathField),
            statementArea.getText(),
            (String) siblingCountCombo.getSelectedItem(),
            selectedDocumentPath(siblingFeeSlipPathField),
            awardsArea.getText(),
            skillsArea.getText()
        );

        if (!result.isValid()) {
            showInlineValidationErrors(result);
            return;
        }

        JOptionPane.showMessageDialog(
            this,
            result.getMessage(),
            "Application Submitted",
            JOptionPane.INFORMATION_MESSAGE
        );
        new ApplicationSubmittedFrame(dataStore, loggedInStudentId, true);
        dispose();
    }

    private void clearForm() {
        clearInlineErrors();
        regNoField.setText(loggedInStudentId);
        studentNameField.setText("");
        emailField.setText("");
        departmentField.setText("Computer Science");
        programCombo.setSelectedIndex(0);
        UserStore.EligibilitySnapshot snapshot = UserStore.getEligibilitySnapshot(loggedInStudentId);
        cgpaField.setText(snapshot == null ? "" : snapshot.cgpa);
        updateScholarshipOptions(null);
        marksheetPathField.setText("");
        billsPathField.setText("");
        incomeSlipPathField.setText("");
        siblingFeeSlipPathField.setText("");
        siblingCountCombo.setSelectedIndex(0);
        awardsArea.setText("");
        skillsArea.setText("");
        marksheetPathField.putClientProperty("sms.selectedDocumentPath", null);
        billsPathField.putClientProperty("sms.selectedDocumentPath", null);
        incomeSlipPathField.putClientProperty("sms.selectedDocumentPath", null);
        siblingFeeSlipPathField.putClientProperty("sms.selectedDocumentPath", null);
        statementArea.setText("");
    }
}

