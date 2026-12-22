package view.auth;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import controller.auth.RegistrationController;
import model.repository.UserStore;
import model.request.RegistrationDomain;
import view.shared.FormFeedback;
import view.shared.PasswordVisibility;
import view.shared.PlaceholderTextField;
import view.shared.PlaceholderPasswordField;
import view.shared.SmsScreenTemplate;
import view.shared.Theme;

/** Shows the account registration form and sends submissions to RegistrationController. */
public class Registration extends SmsScreenTemplate {
    private final RegistrationController controller = new RegistrationController();
    private final JComboBox<String> roleBox = new JComboBox<>(
        new String[] { "Student", "Committee Member" }
    );
    private final JPanel studentIdBlock = new JPanel();
    private final JLabel message = new JLabel(" ");
    private final FormFeedback feedback = new FormFeedback();

    public Registration() {
        super("Create Account");
        setHeaderBackAction(() -> controller.openLogin(this));
        add(welcomePanel(), BorderLayout.WEST);
        add(buildForm(), BorderLayout.CENTER);
        setVisible(true);
    }

    /** Makes the welcome panel also used by the Login screen. */
    public static JPanel welcomePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setPreferredSize(new Dimension(390, 0));
        panel.setBackground(Theme.PRIMARY);
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(150, 35, 35, 35));

        JLabel logo = new JLabel("SMS", SwingConstants.CENTER);
        logo.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 38));
        logo.setForeground(Color.WHITE);

        JLabel title = new JLabel("Welcome to SMS", SwingConstants.CENTER);
        title.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 26));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Scholarship Management System", SwingConstants.CENTER);
        subtitle.setFont(Theme.INPUT_FONT);
        subtitle.setForeground(Theme.ON_DARK_MUTED);

        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        words.add(logo);
        words.add(Box.createVerticalStrut(24));
        words.add(title);
        words.add(Box.createVerticalStrut(8));
        words.add(subtitle);

        panel.add(words, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildForm() {
        JPanel area = new JPanel(new java.awt.GridBagLayout());
        area.setBackground(Theme.PAGE_BG);
        area.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 30, 24, 30));

        JPanel form = Theme.card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(440, 620));

        JLabel title = new JLabel("Create Account");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(14));

        Theme.styleCombo(roleBox);
        addField(form, "Register as", roleBox);

        JComboBox<String> studentIdField = new JComboBox<>();
        studentIdField.addItem("Choose Student ID");
        for (String studentId : UserStore.STUDENT_IDS) {
            studentIdField.addItem(studentId);
        }
        Theme.styleCombo(studentIdField);
        studentIdBlock.setOpaque(false);
        studentIdBlock.setLayout(new BoxLayout(studentIdBlock, BoxLayout.Y_AXIS));
        studentIdBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        addField(studentIdBlock, "Student ID", studentIdField);
        form.add(studentIdBlock);

        JTextField nameField = new PlaceholderTextField("e.g., Ayesha Khan");
        Theme.styleText(nameField);
        addField(form, "Full name", nameField);

        JTextField emailField = new PlaceholderTextField("name@example.com");
        Theme.styleText(emailField);
        addField(form, "Email", emailField);

        JPasswordField passwordField = new PlaceholderPasswordField("At least 8 characters");
        Theme.styleText(passwordField);
        passwordField.setToolTipText("Use at least 8 characters.");
        addField(form, "Password", PasswordVisibility.withToggle(passwordField));

        JPasswordField confirmField = new PlaceholderPasswordField("Re-enter your password");
        Theme.styleText(confirmField);
        confirmField.setToolTipText("Enter the same password again.");
        addField(form, "Confirm password", PasswordVisibility.withToggle(confirmField));

        roleBox.addActionListener(event -> {
            boolean isStudent = "Student".equals(roleBox.getSelectedItem());
            studentIdBlock.setVisible(isStudent);
            form.revalidate();
        });

        JButton createButton = new JButton("Create Account");
        Theme.styleButton(createButton);
        createButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        createButton.addActionListener(event -> {
            feedback.clearHighlights();

            String role = (String) roleBox.getSelectedItem();
            Object selectedId = studentIdField.getSelectedItem();
            boolean isStudent = "Student".equals(role);

            feedback.markMissing(
                roleBox, role == null || role.trim().isEmpty()
            );
            feedback.markMissing(
                studentIdField,
                isStudent && (selectedId == null || "Choose Student ID".equals(selectedId))
            );
            feedback.markMissing(nameField, nameField.getText().trim().isEmpty());
            feedback.markMissing(emailField, emailField.getText().trim().isEmpty());
            feedback.markMissing(
                passwordField, new String(passwordField.getPassword()).trim().isEmpty()
            );
            feedback.markMissing(
                confirmField, new String(confirmField.getPassword()).trim().isEmpty()
            );

            String studentId = selectedId == null
                || "Choose Student ID".equals(selectedId) ? "" : selectedId.toString();
            RegistrationDomain formData = new RegistrationDomain(
                role,
                studentId,
                nameField.getText(),
                emailField.getText(),
                new String(passwordField.getPassword()),
                new String(confirmField.getPassword())
            );
            String result = controller.register(formData);
            if (result == null) {
                message.setForeground(Theme.TEXT_MUTED);
                message.setText("Account created. You can log in now.");
            } else {
                showError(result);
            }
        });
        form.add(Box.createVerticalStrut(8));
        form.add(createButton);

        JButton loginLink = new JButton("Already have an account? Log in");
        Theme.styleLink(loginLink);
        loginLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginLink.addActionListener(event -> controller.openLogin(this));
        form.add(loginLink);

        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(message);

        area.add(form);
        return area;
    }

    private void showError(String text) {
        message.setForeground(FormFeedback.ERROR_COLOR);
        message.setText(text);
    }

    private void addField(JPanel form, String labelText, JComponent input) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = Theme.label(labelText);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setPreferredSize(Theme.INPUT_SIZE);
        input.setMaximumSize(Theme.INPUT_SIZE);

        field.add(label);
        field.add(Box.createVerticalStrut(4));
        field.add(input);
        field.add(Box.createVerticalStrut(10));
        form.add(field);
    }
}







