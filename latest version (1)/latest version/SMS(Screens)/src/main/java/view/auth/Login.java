package view.auth;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import controller.auth.LoginController;
import model.repository.UserStore;
import model.request.LoginDomain;
import view.shared.FormFeedback;
import view.shared.PasswordVisibility;
import view.shared.PlaceholderTextField;
import view.shared.PlaceholderPasswordField;
import view.shared.SmsScreenTemplate;
import view.shared.Theme;

/** Shows the login form and sends button actions to LoginController. */
public class Login extends SmsScreenTemplate {
    private final LoginController controller = new LoginController();
    private final JComboBox<String> roleBox = new JComboBox<>(
        new String[] { "Student", "Committee Member" }
    );
    private final JLabel idLabel = Theme.label("Student ID");
    private final JLabel message = new JLabel(" ");
    private final FormFeedback feedback = new FormFeedback();

    public Login() {
        super("Log In");
        add(Registration.welcomePanel(), BorderLayout.WEST);
        add(buildForm(), BorderLayout.CENTER);
        setVisible(true);
    }

    private JPanel buildForm() {
        JPanel area = new JPanel(new java.awt.GridBagLayout());
        area.setBackground(Theme.PAGE_BG);
        area.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 30, 24, 30));

        JPanel form = Theme.card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(440, 460));

        JLabel title = new JLabel("Log In");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(18));

        Theme.styleCombo(roleBox);
        addField(form, "Log in as", roleBox);

        JComboBox<String> idBox = new JComboBox<>();
        idBox.addItem("Choose Student ID");
        for (String studentId : UserStore.STUDENT_IDS) idBox.addItem(studentId);
        idBox.setSelectedIndex(0);
        Theme.styleCombo(idBox);

        JTextField committeeEmailField = new PlaceholderTextField("name@example.com");
        Theme.styleText(committeeEmailField);

        CardLayout identifierLayout = new CardLayout();
        JPanel identifierPanel = new JPanel(identifierLayout);
        identifierPanel.setOpaque(false);
        identifierPanel.add(idBox, "student");
        identifierPanel.add(committeeEmailField, "committee");
        identifierLayout.show(identifierPanel, "student");
        addField(form, idLabel, identifierPanel);

        JPasswordField passwordField = new PlaceholderPasswordField("Enter your password");
        Theme.styleText(passwordField);
        passwordField.setToolTipText("Enter your account password.");
        addField(form, Theme.label("Password"), PasswordVisibility.withToggle(passwordField));

        roleBox.addActionListener(event -> {
            boolean isStudent = "Student".equals(roleBox.getSelectedItem());
            idLabel.setText(isStudent ? "Student ID" : "Email");
            identifierLayout.show(identifierPanel, isStudent ? "student" : "committee");
            feedback.clearHighlights();
        });

        JButton loginButton = new JButton("Log In");
        Theme.styleButton(loginButton);
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.addActionListener(event -> {
            feedback.clearHighlights();

            String role = (String) roleBox.getSelectedItem();
            boolean isStudent = "Student".equals(role);
            Object enteredValue = isStudent
                ? idBox.getSelectedItem() : committeeEmailField.getText();
            String identifier = enteredValue == null ? "" : enteredValue.toString().trim();
            String password = new String(passwordField.getPassword());

            feedback.markMissing(
                roleBox, role == null || role.trim().isEmpty()
            );
            boolean missingIdentifier = isStudent
                ? idBox.getSelectedIndex() <= 0 : identifier.isEmpty();
            feedback.markMissing(isStudent ? idBox : committeeEmailField, missingIdentifier);
            feedback.markMissing(
                passwordField, password.trim().isEmpty()
            );

            if (role == null || missingIdentifier || password.trim().isEmpty()) {
                showError("Enter your account details to log in.");
                return;
            }

            LoginDomain login = new LoginDomain(role, identifier, password);
            String error = controller.login(login, this);
            if (error != null) {
                showError(error);
            }
        });
        form.add(Box.createVerticalStrut(8));
        form.add(loginButton);

        JButton registerLink = new JButton("Need an account? Create one");
        Theme.styleLink(registerLink);
        registerLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerLink.addActionListener(event -> controller.openRegistration(this));
        form.add(registerLink);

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

    private void addField(JPanel form, JLabel label, JComponent input) {
        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        Dimension loginInputSize = new Dimension(300, 40);
        input.setPreferredSize(loginInputSize);
        input.setMaximumSize(loginInputSize);
        field.add(label);
        field.add(Box.createVerticalStrut(4));
        field.add(input);
        field.add(Box.createVerticalStrut(12));
        form.add(field);
    }

    private void addField(JPanel form, String labelText, JComponent input) {
        addField(form, Theme.label(labelText), input);
    }
}







