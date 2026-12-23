package view;

import controller.*;
import model.*;
import javax.swing.*;                       // Provides GUI components like JFrame, JTextField, JButton, JComboBox
import java.awt.*;                          // Provides layouts, fonts, colors, and spacing
import java.awt.event.ActionListener;       // Handles button and dropdown events
import java.io.File;                        // Reads selected file name from JFileChooser
import java.util.List;

// MVC View Class: SubmitApplicationFrame (Use Case 5: Submit Application / Apply for Scholarship)
// Delegates input validation, FR-18 file format checks, BR-04/BR-05 enforcement,
// and persistence to SubmitApplicationController and shared ScholarshipDataStore.
public class SubmitApplicationFrame extends JFrame {

    private static final Color NAVY = new Color(16, 42, 67);
    private static final Color NAVY_ACTIVE = new Color(28, 61, 94);
    private static final Color SIDEBAR_TEXT = new Color(214, 224, 235);
    private static final Color SIDEBAR_MUTED = new Color(176, 196, 214);
    private static final Color BG_LIGHT = new Color(244, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(220, 227, 236);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color READONLY_BG = new Color(248, 250, 252);

    private static final Font BRAND_FONT = new Font("Arial", Font.BOLD, 24);
    private static final Font HEADER_FONT = new Font("Arial", Font.BOLD, 22);
    private static final Font SECTION_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font SUBTITLE_FONT = new Font("Arial", Font.PLAIN, 13);
    private static final Font SIDEBAR_USER_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font SIDEBAR_FONT = new Font("Arial", Font.PLAIN, 13);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 12);
    private static final Font SMALL_FONT = new Font("Arial", Font.PLAIN, 12);
    private static final Font BUTTON_FONT = new Font("Arial", Font.BOLD, 12);

    private final ScholarshipDataStore dataStore;
    private final String loggedInStudentId;
    private final SubmitApplicationController controller;

    private JTextField regNoField;
    private JTextField studentNameField;
    private JTextField emailField;
    private JTextField departmentField;
    private JComboBox<String> programCombo;
    private JTextField cgpaField;

    private JComboBox<Scholarship> scholarshipCombo;
    private JTextField categoryField;
    private JTextField offeredProgramField;
    private JTextField deadlineField;
    private JCheckBox eligibilityConfirmedCheck;

    private JTextField marksheetPathField;
    private JTextField idCardPathField;
    private JTextField billsPathField;
    private JTextField incomeSlipPathField;
    private JTextArea statementArea;

    private JLabel systemInfoLabel;
    private JButton clearButton;
    private JButton submitButton;

    public SubmitApplicationFrame() {
        this(ScholarshipDataStore.getInstance(), "S-2026-014", -1);
    }

    public SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId) {
        this(dataStore, loggedInStudentId, -1);
    }

    public SubmitApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId, int preselectedScholarshipId) {
        this.dataStore = dataStore == null ? ScholarshipDataStore.getInstance() : dataStore;
        this.loggedInStudentId = (loggedInStudentId == null || loggedInStudentId.trim().isEmpty())
            ? "S-2026-014"
            : loggedInStudentId.trim();
        this.controller = new SubmitApplicationController(this.dataStore);

        setTitle("SMS - Submit Application");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // -------------------- LEFT NAVY SIDEBAR (Student Portal) --------------------
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 20, 24, 20));

        JPanel sidebarTop = new JPanel();
        sidebarTop.setLayout(new BoxLayout(sidebarTop, BoxLayout.Y_AXIS));
        sidebarTop.setOpaque(false);

        JLabel brandLabel = new JLabel("SMS");
        brandLabel.setFont(BRAND_FONT);
        brandLabel.setForeground(Color.WHITE);
        sidebarTop.add(brandLabel);
        sidebarTop.add(Box.createVerticalStrut(22));

        JLabel roleTitleLabel = new JLabel("Student");
        roleTitleLabel.setFont(SIDEBAR_USER_FONT);
        roleTitleLabel.setForeground(Color.WHITE);
        sidebarTop.add(roleTitleLabel);

        JLabel subRoleLabel = new JLabel("Student ID: " + this.loggedInStudentId);
        subRoleLabel.setFont(SMALL_FONT);
        subRoleLabel.setForeground(SIDEBAR_MUTED);
        sidebarTop.add(subRoleLabel);
        sidebarTop.add(Box.createVerticalStrut(14));

        JSeparator divider = new JSeparator();
        divider.setForeground(new Color(40, 72, 104));
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sidebarTop.add(divider);
        sidebarTop.add(Box.createVerticalStrut(16));

        sidebarTop.add(createSidebarButton("Submit Application", true, e -> {}));
        sidebarTop.add(Box.createVerticalStrut(6));
        sidebarTop.add(createSidebarButton("Track Application", false, e -> {
            new TrackApplicationFrame(this.dataStore, this.loggedInStudentId);
            dispose();
        }));
        sidebarTop.add(Box.createVerticalStrut(6));
        sidebarTop.add(createSidebarButton("View Feedback", false, e -> {
            new ViewFeedbackFrame(this.dataStore, this.loggedInStudentId);
            dispose();
        }));

        sidebar.add(sidebarTop, BorderLayout.NORTH);

        JButton closeButton = createSidebarButton("Close", false, e -> dispose());
        sidebar.add(closeButton, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);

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
            "Complete student details, choose an advertised scholarship for your program, and attach PDF/DOCX documents."
        );
        pageSubtitle.setFont(SUBTITLE_FONT);
        pageSubtitle.setForeground(TEXT_MUTED);
        titleGroup.add(pageSubtitle);
        headerPanel.add(titleGroup, BorderLayout.WEST);

        systemInfoLabel = new JLabel();
        systemInfoLabel.setFont(SMALL_FONT);
        systemInfoLabel.setForeground(TEXT_MUTED);
        refreshSystemInfoLabel();
        headerPanel.add(systemInfoLabel, BorderLayout.EAST);

        contentContainer.add(headerPanel, BorderLayout.NORTH);

        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_GRAY),
            BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        addSectionHeader(formCard, gbc, 0, "1. Student & Academic Information");

        regNoField = new JTextField(18);
        studentNameField = new JTextField(18);
        emailField = new JTextField(18);
        departmentField = new JTextField("Computer Science", 18);
        programCombo = new JComboBox<>(new String[]{"BS", "MS", "MPhil", "PhD"});
        cgpaField = new JTextField(18);

        prefillStudentProfile();

        addTwoColumnRow(formCard, gbc, 1, "Registration No *:", regNoField, "Student Name *:", studentNameField);
        addTwoColumnRow(formCard, gbc, 2, "University Email *:", emailField, "Department *:", departmentField);
        addTwoColumnRow(formCard, gbc, 3, "Enrolled Program *:", programCombo, "Current CGPA *:", cgpaField);

        addSectionHeader(formCard, gbc, 4, "2. Scholarship Selection (BR-01, BR-02, BR-05)");

        List<Scholarship> advertised = controller.getAdvertisedScholarships();
        scholarshipCombo = new JComboBox<>(advertised.toArray(new Scholarship[0]));
        if (preselectedScholarshipId > 0) {
            for (int i = 0; i < scholarshipCombo.getItemCount(); i++) {
                if (scholarshipCombo.getItemAt(i).getScholarshipId() == preselectedScholarshipId) {
                    scholarshipCombo.setSelectedIndex(i);
                    break;
                }
            }
        }

        categoryField = createReadOnlyField();
        offeredProgramField = createReadOnlyField();
        deadlineField = createReadOnlyField();

        addTwoColumnRow(formCard, gbc, 5, "Scholarship *:", scholarshipCombo, "Category (BR-01):", categoryField);
        addTwoColumnRow(formCard, gbc, 6, "Offered Program:", offeredProgramField, "Deadline:", deadlineField);

        eligibilityConfirmedCheck = new JCheckBox(
            "I confirm I have checked eligibility criteria for the selected scholarship (FR-17)"
        );
        eligibilityConfirmedCheck.setOpaque(false);
        eligibilityConfirmedCheck.setFont(SMALL_FONT);
        gbc.gridx = 1;
        gbc.gridy = 7;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        formCard.add(eligibilityConfirmedCheck, gbc);

        addSectionHeader(formCard, gbc, 8, "3. Upload Supporting Documents (PDF or DOCX only)");

        marksheetPathField = createReadOnlyField();
        idCardPathField = createReadOnlyField();
        billsPathField = createReadOnlyField();
        incomeSlipPathField = createReadOnlyField();

        addFileUploadRow(formCard, gbc, 9, "Marksheets / Degree *:", marksheetPathField);
        addFileUploadRow(formCard, gbc, 10, "Student ID Card *:", idCardPathField);
        addFileUploadRow(formCard, gbc, 11, "Utility Bills (Need based):", billsPathField);
        addFileUploadRow(formCard, gbc, 12, "Income Slip (Need based):", incomeSlipPathField);

        JLabel statementLabel = new JLabel("Applicant Statement:");
        statementLabel.setFont(LABEL_FONT);
        gbc.gridx = 0;
        gbc.gridy = 13;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formCard.add(statementLabel, gbc);

        statementArea = new JTextArea(2, 36);
        statementArea.setLineWrap(true);
        statementArea.setWrapStyleWord(true);
        JScrollPane statementScroll = new JScrollPane(statementArea);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        formCard.add(statementScroll, gbc);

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
        gbc.gridy = 14;
        gbc.gridwidth = 4;
        formCard.add(buttonPanel, gbc);

        JScrollPane formScroll = new JScrollPane(formCard);
        formScroll.setBorder(null);
        contentContainer.add(formScroll, BorderLayout.CENTER);
        add(contentContainer, BorderLayout.CENTER);

        scholarshipCombo.addActionListener(e -> updateSelectedScholarshipFields());
        clearButton.addActionListener(e -> clearForm());
        submitButton.addActionListener(e -> submitApplication());

        updateSelectedScholarshipFields();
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
            programCombo.setSelectedItem(profile.getProgram());
            cgpaField.setText(String.format("%.2f", profile.getCgpa()));
        } else {
            regNoField.setText(loggedInStudentId);
        }
    }

    private void refreshSystemInfoLabel() {
        systemInfoLabel.setText(
            "Next App ID: " + controller.getNextApplicationId()
            + "  |  Date: " + controller.getTodayFormatted()
            + "  |  Status: Pending"
        );
    }

    private JButton createSidebarButton(String text, boolean active, ActionListener action) {
        JButton btn = new JButton(text);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(SIDEBAR_FONT);
        btn.setForeground(active ? Color.WHITE : SIDEBAR_TEXT);
        btn.setBackground(active ? NAVY_ACTIVE : NAVY);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(active);
        btn.setOpaque(active);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btn.addActionListener(action);
        return btn;
    }

    private JTextField createReadOnlyField() {
        JTextField field = new JTextField(18);
        field.setEditable(false);
        field.setBackground(READONLY_BG);
        return field;
    }

    private void addSectionHeader(JPanel panel, GridBagConstraints gbc, int row, String title) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        JLabel label = new JLabel(title);
        label.setFont(SECTION_FONT);
        label.setForeground(NAVY);
        label.setBorder(BorderFactory.createEmptyBorder(row == 0 ? 0 : 6, 0, 2, 0));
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

    private void addFileUploadRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField pathField) {
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setFont(LABEL_FONT);
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        panel.add(pathField, gbc);

        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JButton browseBtn = new JButton("Choose File (PDF/DOCX)");
        browseBtn.setFont(SMALL_FONT);
        browseBtn.addActionListener(e -> chooseDocumentFile(pathField));
        panel.add(browseBtn, gbc);
    }

    private void chooseDocumentFile(JTextField targetField) {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            targetField.setText(file.getName());
        }
    }

    private void updateSelectedScholarshipFields() {
        Scholarship selected = (Scholarship) scholarshipCombo.getSelectedItem();
        if (selected == null) return;
        categoryField.setText(selected.getCategory());
        offeredProgramField.setText(selected.getProgram());
        deadlineField.setText(selected.getDeadline());
    }

    private void submitApplication() {
        ValidationResult result = controller.submitApplication(
            regNoField.getText(),
            studentNameField.getText(),
            emailField.getText(),
            departmentField.getText(),
            (String) programCombo.getSelectedItem(),
            cgpaField.getText(),
            (Scholarship) scholarshipCombo.getSelectedItem(),
            eligibilityConfirmedCheck.isSelected(),
            marksheetPathField.getText(),
            idCardPathField.getText(),
            billsPathField.getText(),
            incomeSlipPathField.getText(),
            statementArea.getText()
        );

        if (!result.isValid()) {
            JOptionPane.showMessageDialog(
                this,
                result.getMessage(),
                "Validation Error",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        refreshSystemInfoLabel();
        JOptionPane.showMessageDialog(
            this,
            result.getMessage(),
            "Application Submitted",
            JOptionPane.INFORMATION_MESSAGE
        );
        clearForm();
    }

    private void clearForm() {
        regNoField.setText("");
        studentNameField.setText("");
        emailField.setText("");
        departmentField.setText("Computer Science");
        programCombo.setSelectedIndex(0);
        cgpaField.setText("");
        if (scholarshipCombo.getItemCount() > 0) {
            scholarshipCombo.setSelectedIndex(0);
        }
        eligibilityConfirmedCheck.setSelected(false);
        marksheetPathField.setText("");
        idCardPathField.setText("");
        billsPathField.setText("");
        incomeSlipPathField.setText("");
        statementArea.setText("");
        updateSelectedScholarshipFields();
    }
}
