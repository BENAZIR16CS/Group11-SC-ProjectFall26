package view.student;

import controller.student.FeedbackController;
import controller.student.StudentDashboardController;
import controller.student.ValidationResult;
import model.repository.student.ScholarshipDataStore;
import view.shared.PlaceholderTextArea;
import view.shared.Sidebar;
import view.shared.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Simple student form for asking the committee to clarify a final result. */
public class ViewFeedbackFrame extends JFrame {
    private static final Color NAVY = new Color(16, 42, 67);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private final String loggedInStudentId;
    private final FeedbackController controller;
    private final JTextArea requestArea = new PlaceholderTextArea(
        7, 50, "Write your feedback request about your final result...");

    public ViewFeedbackFrame() {
        this(ScholarshipDataStore.getInstance(), "S-2026-015");
    }

    public ViewFeedbackFrame(String loggedInStudentId) {
        this(ScholarshipDataStore.getInstance(), loggedInStudentId);
    }

    public ViewFeedbackFrame(ScholarshipDataStore dataStore, String loggedInStudentId) {
        this.loggedInStudentId = loggedInStudentId == null ? "" : loggedInStudentId.trim();
        ScholarshipDataStore store = dataStore == null ? ScholarshipDataStore.getInstance() : dataStore;
        this.controller = new FeedbackController(store);

        setTitle("SMS - Request Feedback");
        setSize(1000, 700);
        setMinimumSize(new Dimension(780, 560));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(Theme.systemHeader(() -> {
            new StudentDashboard();
            dispose();
        }), BorderLayout.NORTH);
        add(Sidebar.create(true, "Request Feedback", item ->
            new StudentDashboardController().openOption(item, this, store, this.loggedInStudentId)), BorderLayout.WEST);

        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));

        JLabel title = new JLabel("Request Feedback");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        JLabel instructions = new JLabel("Write a message asking the committee about your final result.");
        instructions.setFont(Theme.INPUT_FONT);
        instructions.setForeground(TEXT_MUTED);
        JPanel heading = new JPanel(new BorderLayout(0, 7));
        heading.setOpaque(false);
        heading.add(title, BorderLayout.NORTH);
        heading.add(instructions, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);

        JPanel form = new view.shared.RoundedPanel(new BorderLayout(0, 14), Color.WHITE,
            new Color(210, 220, 230), 16, new java.awt.Insets(22, 24, 22, 24));
        JLabel requestLabel = new JLabel("Your request");
        requestLabel.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 14));
        requestLabel.setForeground(NAVY);
        form.add(requestLabel, BorderLayout.NORTH);

        requestArea.setLineWrap(true);
        requestArea.setWrapStyleWord(true);
        requestArea.setFont(Theme.INPUT_FONT);
        requestArea.setBorder(Theme.inputBorder());
        requestArea.setFont(Theme.INPUT_FONT);
        form.add(new JScrollPane(requestArea), BorderLayout.CENTER);

        JButton requestButton = new JButton("Request");
        Theme.styleButton(requestButton);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(requestButton);
        form.add(actions, BorderLayout.SOUTH);
        page.add(form, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        requestButton.addActionListener(event -> sendRequest());
        setVisible(true);
    }

    private void sendRequest() {
        ValidationResult result = controller.requestFeedback(loggedInStudentId, requestArea.getText());
        if (result.isValid()) {
            requestArea.setText("");
            JOptionPane.showMessageDialog(this, "Your request has been sent.",
                "Request sent", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.getMessage(),
                "Request not sent", JOptionPane.WARNING_MESSAGE);
        }
    }
}
