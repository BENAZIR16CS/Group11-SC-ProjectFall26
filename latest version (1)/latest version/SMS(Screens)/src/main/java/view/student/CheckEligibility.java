package view.student;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import controller.student.EligibilityController;
import controller.student.StudentDashboardController;
import controller.shared.ValidationRules;
import model.repository.UserStore;
import view.shared.FormFeedback;
import view.shared.PlaceholderTextField;
import view.shared.Sidebar;
import view.shared.SmsScreenTemplate;
import view.shared.Theme;

/** Shows the information form for the eligibility screen. */
public class CheckEligibility extends SmsScreenTemplate {
    private final EligibilityController controller = new EligibilityController();
    private final FormFeedback feedback = new FormFeedback();
    private final JLabel message = new JLabel("Enter your information and check it.");

    private final JTextField studentIdField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField cgpaField = new PlaceholderTextField("e.g., 3.25 (0.00–4.00)");
    private final JLabel cgpaError = new JLabel(" ");
    private final JTextField incomeField = new PlaceholderTextField("e.g., 45000");
    private final JTextField billsField = new PlaceholderTextField("e.g., 12000");
    private final JComboBox<String> familyMembersBox = new JComboBox<>(buildFamilyMemberOptions());
    private final JCheckBox orphanBox = new JCheckBox("I am an orphan");

    private static String[] buildFamilyMemberOptions() {
        String[] options = new String[31];
        options[0] = "Choose total family members";
        for (int i = 1; i <= 30; i++) options[i] = Integer.toString(i);
        return options;
    }

    public CheckEligibility() {
        super("Check Eligibility");
        // The authenticated account is the source of identity; don't ask the student
        // to re-enter or select an ID/email on this workflow screen.
        if (UserStore.currentUser != null) {
            studentIdField.setText(UserStore.currentUser.studentId);
            emailField.setText(UserStore.currentUser.email);
        }
        studentIdField.setEditable(false);
        studentIdField.setFocusable(false);
        studentIdField.setToolTipText("Loaded from your registered student account.");
        emailField.setEditable(false);
        emailField.setFocusable(false);
        emailField.setToolTipText("Loaded from your registered student account.");
        setHeaderBackAction(() -> controller.goBack(this));
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.PAGE_BG);
        page.add(buildForm(), BorderLayout.CENTER);
        Sidebar sidebar = Sidebar.create(true, "Check Eligibility Criteria", item -> {
            String studentId = UserStore.currentUser == null ? "" : UserStore.currentUser.studentId;
            new StudentDashboardController().openOption(item, this, null, studentId);
        });
        add(sidebar, BorderLayout.WEST);
        add(page, BorderLayout.CENTER);
        setVisible(true);
    }

    private JPanel buildForm() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel form = Theme.card();
        form.setLayout(new GridBagLayout());
        form.setPreferredSize(new Dimension(620, 460));

        addRow(form, 0, "Student ID", studentIdField);
        addRow(form, 1, "Email", emailField);
        Theme.styleText(cgpaField);
        JPanel cgpaInput = new JPanel(new BorderLayout(0, 2));
        cgpaInput.setOpaque(false);
        cgpaError.setForeground(FormFeedback.ERROR_COLOR);
        cgpaError.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.PLAIN, 11));
        cgpaInput.add(cgpaField, BorderLayout.CENTER);
        cgpaInput.add(cgpaError, BorderLayout.SOUTH);
        addRow(form, 2, "CGPA (0.00 to 4.00)", cgpaInput);
        addRow(form, 3, "Monthly family income (PKR)", incomeField);
        addRow(form, 4, "Monthly bills (PKR)", billsField);
        addRow(form, 5, "Total family members", familyMembersBox);
        familyMembersBox.setToolTipText("Count yourself and everyone in your immediate household.");

        orphanBox.setBackground(Color.WHITE);
        orphanBox.setFont(Theme.INPUT_FONT);
        orphanBox.setToolTipText("Recorded as applicant information; Need-Based eligibility depends on income and CGPA.");
        GridBagConstraints check = new GridBagConstraints();
        check.gridx = 1;
        check.gridy = 6;
        check.anchor = GridBagConstraints.WEST;
        check.insets = new Insets(8, 8, 8, 8);
        form.add(orphanBox, check);

        JButton checkButton = new JButton("Check Eligibility");
        Theme.styleButton(checkButton);
        checkButton.addActionListener(event -> checkForm());
        JPanel formActions = new JPanel(new BorderLayout(12, 0));
        formActions.setOpaque(false);
        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        formActions.add(message, BorderLayout.CENTER);
        formActions.add(checkButton, BorderLayout.EAST);
        GridBagConstraints actions = new GridBagConstraints();
        actions.gridx = 0;
        actions.gridy = 7;
        actions.gridwidth = 2;
        actions.weightx = 1;
        actions.weighty = 1;
        actions.fill = GridBagConstraints.HORIZONTAL;
        actions.anchor = GridBagConstraints.SOUTH;
        actions.insets = new Insets(22, 8, 8, 8);
        form.add(formActions, actions);

        page.add(form);
        return page;
    }

    private void addRow(JPanel form, int row, String labelText, Component input) {
        GridBagConstraints labelPosition = new GridBagConstraints();
        labelPosition.gridx = 0;
        labelPosition.gridy = row;
        labelPosition.anchor = GridBagConstraints.WEST;
        labelPosition.insets = new Insets(8, 8, 8, 14);
        form.add(Theme.label(labelText), labelPosition);

        if (input instanceof JTextField) {
            Theme.styleText((JTextField) input);
        } else if (input instanceof JComboBox<?>) {
            Theme.styleCombo((JComboBox<?>) input);
        }

        GridBagConstraints inputPosition = new GridBagConstraints();
        inputPosition.gridx = 1;
        inputPosition.gridy = row;
        inputPosition.fill = GridBagConstraints.HORIZONTAL;
        inputPosition.weightx = 1;
        inputPosition.insets = new Insets(8, 8, 8, 8);
        form.add(input, inputPosition);
    }

    private void checkForm() {
        feedback.clearHighlights();
        cgpaError.setText(" ");

        String studentId = UserStore.currentUser == null
            ? "" : UserStore.currentUser.studentId;
        UserStore.clearEligibilityCheck(studentId);
        String registeredEmail = UserStore.currentUser == null
            ? "" : UserStore.currentUser.email;
        String cgpaText = cgpaField.getText().trim();
        String cgpaValidation = ValidationRules.nonNegativeNumberError("CGPA", cgpaText);
        if (cgpaValidation == null) {
            double cgpa = Double.parseDouble(cgpaText);
            if (cgpa > 4.0) cgpaValidation = "CGPA must be between 0.00 and 4.00.";
        }
        if (cgpaValidation != null) {
            feedback.markMissing(cgpaField, true);
            cgpaError.setText(cgpaValidation);
            message.setForeground(FormFeedback.ERROR_COLOR);
            message.setText("Please correct the highlighted field.");
            return;
        }

        boolean orphan = orphanBox.isSelected();
        feedback.markMissing(studentIdField, studentId.isEmpty());
        feedback.markMissing(emailField, registeredEmail.trim().isEmpty());
        feedback.markMissing(cgpaField, false);

        feedback.markMissing(incomeField, incomeField.getText().trim().isEmpty());
        feedback.markMissing(billsField, billsField.getText().trim().isEmpty());
        feedback.markMissing(familyMembersBox, familyMembersBox.getSelectedIndex() == 0);

        String result = controller.checkEligibility(
            studentId,
            registeredEmail,
            cgpaText,
            incomeField.getText(),
            billsField.getText(),
            (String) familyMembersBox.getSelectedItem(),
            orphan
        );

        if (result.startsWith("Eligible") || result.startsWith("Not eligible")) {
            if (result.startsWith("Eligible")) {
                java.util.List<String> eligibleCategories = controller.getEligibleCategories(result);
                UserStore.markEligibilityPassed(studentId, eligibleCategories, cgpaText,
                    incomeField.getText().trim(), billsField.getText().trim(),
                    Integer.parseInt((String) familyMembersBox.getSelectedItem()), orphan);
                message.setForeground(new Color(4, 120, 87));
                message.setText("Eligibility checked: you qualify. Submit Application is now available.");
                showEligibleResult(result, eligibleCategories, studentId);
            } else {
                message.setForeground(FormFeedback.ERROR_COLOR);
                message.setText("Eligibility checked: you do not qualify. Submit Application remains unavailable.");
                JOptionPane.showMessageDialog(this, result, "Eligibility Result", JOptionPane.WARNING_MESSAGE);
            }
        } else {
            showError(result);
        }
    }

    private void showEligibleResult(String result, java.util.List<String> categories, String studentId) {
        model.repository.student.ScholarshipDataStore store = model.repository.student.ScholarshipDataStore.getInstance();
        java.util.Set<String> alreadyApplied = new java.util.LinkedHashSet<>();
        try {
            for (model.domain.student.Application application : store.findApplicationsForStudent(studentId, null)) {
                if (categories.stream().anyMatch(category -> category.equalsIgnoreCase(application.getCategory()))) {
                    alreadyApplied.add(application.getCategory());
                }
            }
        } catch (RuntimeException error) {
            JOptionPane.showMessageDialog(this,
                "Eligibility was checked, but previous applications could not be loaded from MySQL: " + error.getMessage(),
                "Database connection", JOptionPane.ERROR_MESSAGE);
            return;
        }

        java.util.List<String> remaining = categories.stream()
            .filter(category -> alreadyApplied.stream().noneMatch(category::equalsIgnoreCase))
            .toList();
        if (!alreadyApplied.isEmpty() && remaining.isEmpty()) {
            new ApplicationSubmittedFrame(store, studentId);
            dispose();
            return;
        }
        if (!alreadyApplied.isEmpty() && remaining.size() == 1) {
            String appliedCategory = alreadyApplied.iterator().next();
            String nextCategory = remaining.get(0);
            int choice = JOptionPane.showConfirmDialog(this,
                "You have already applied for the " + appliedCategory
                    + " scholarship. Would you like to apply in the " + nextCategory + " category instead?",
                "Apply in the other category", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) openApplicationForCategory(studentId, nextCategory);
            else new ApplicationSubmittedFrame(store, studentId);
            dispose();
            return;
        }

        if (categories.size() > 1) {
            Object[] options = {"Need-Based Application", "Merit-Based Application", "Later"};
            int choice = JOptionPane.showOptionDialog(
                this,
                result + "\n\nChoose the category you want to apply for:",
                "Choose Scholarship Category",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
            );
            if (choice == 0) openApplicationForCategory(studentId, "Need Based");
            else if (choice == 1) openApplicationForCategory(studentId, "Merit Based");
            return;
        }

        String category = categories.get(0);
        Object[] options = {"Start Filling Application", "Later"};
        int choice = JOptionPane.showOptionDialog(
            this,
            result + "\n\nYou can start your " + category + " application now.",
            "Eligibility Result",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.INFORMATION_MESSAGE,
            null,
            options,
            options[0]
        );
        if (choice == 0) openApplicationForCategory(studentId, category);
    }

    private void openApplicationForCategory(String studentId, String category) {
        new SubmitApplicationFrame(
            model.repository.student.ScholarshipDataStore.getInstance(), studentId, category);
        dispose();
    }

    private void showError(String text) {
        message.setForeground(FormFeedback.ERROR_COLOR);
        message.setText(text);
    }


}


