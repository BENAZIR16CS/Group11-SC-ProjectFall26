package view.student;

import controller.student.FeedbackController;
import controller.student.StudentDashboardController;
import controller.student.ValidationResult;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import model.repository.FeedbackRepository.RequestHistory;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.repository.FeedbackRepository.ApplicationChoice;
import model.repository.student.ScholarshipDataStore;
import view.shared.Sidebar;
import view.shared.Theme;

/** Student form for requesting clarification on a finalized application. */
public final class RequestFeedbackFrame extends JFrame {
    private final FeedbackController controller = new FeedbackController();
    private final JComboBox<ApplicationChoice> applications = new JComboBox<>();
    private final JTextArea message = new JTextArea(7, 40);
    private final String studentId;
    private final JComboBox<RequestHistory> history = new JComboBox<>();
    private final JTextArea reply = new JTextArea(5, 40);

    public RequestFeedbackFrame(ScholarshipDataStore store, String studentId) {
        this(store, studentId, false);
    }

    public RequestFeedbackFrame(ScholarshipDataStore store, String studentId, boolean showReplies) {
        this.studentId = studentId;
        Theme.setupFrame(this, "Request Feedback");
        add(Theme.systemHeader(() -> { new StudentDashboard(); dispose(); }), BorderLayout.NORTH);
        add(Sidebar.create(true, "Request Feedback", item ->
            new StudentDashboardController().openOption(item, this, store, studentId)), BorderLayout.WEST);
        JPanel page = new JPanel(new BorderLayout(0, 15));
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));
        JPanel fields = new JPanel(new BorderLayout(0, 12));
        fields.setOpaque(false);
        fields.add(new JLabel("Choose a finalized application"), BorderLayout.NORTH);
        Theme.styleCombo(applications);
        fields.add(applications, BorderLayout.CENTER);
        JPanel form = new JPanel(new BorderLayout(0, 14));
        form.setOpaque(false);
        form.add(fields, BorderLayout.NORTH);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        form.add(new JScrollPane(message), BorderLayout.CENTER);
        JButton send = new JButton("Request Feedback");
        Theme.styleButton(send);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(send);
        form.add(actions, BorderLayout.SOUTH);
        JLabel title = new JLabel("Request Feedback");
        title.setFont(Theme.TITLE_FONT);
        page.add(title, BorderLayout.NORTH);
        javax.swing.JTabbedPane tabs = new javax.swing.JTabbedPane();
        tabs.addTab("Send request", form);
        JPanel replies = new JPanel(new BorderLayout(0, 10));
        JPanel controls = new JPanel(new BorderLayout(8, 0));
        JButton refresh = new JButton("Refresh");
        controls.add(history, BorderLayout.CENTER);
        controls.add(refresh, BorderLayout.EAST);
        replies.add(controls, BorderLayout.NORTH);
        reply.setEditable(false);
        reply.setLineWrap(true);
        reply.setWrapStyleWord(true);
        replies.add(new JScrollPane(reply), BorderLayout.CENTER);
        history.addActionListener(event -> showReply());
        refresh.addActionListener(event -> loadHistory());
        tabs.addTab("View Feedback", replies);
        if (showReplies) tabs.setSelectedIndex(1);
        page.add(tabs, BorderLayout.CENTER);
        loadHistory();
        add(page, BorderLayout.CENTER);
        try {
            List<ApplicationChoice> choices = controller.finalApplications(studentId);
            choices.forEach(applications::addItem);
            send.setEnabled(!choices.isEmpty());
            if (choices.isEmpty()) message.setText("No finalized applications available yet.");
        } catch (RuntimeException e) {
            send.setEnabled(false);
            message.setText("Could not load finalized applications.");
        }
        send.addActionListener(event -> {
            ApplicationChoice choice = (ApplicationChoice) applications.getSelectedItem();
            ValidationResult result = controller.requestFeedback(studentId, choice == null ? 0 : choice.id(), message.getText());
            JOptionPane.showMessageDialog(this, result.getMessage(), "Request Feedback",
                result.isValid() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
            if (result.isValid()) {
                message.setText("");
                loadHistory();
                tabs.setSelectedIndex(1);
            }
        });
        setVisible(true);
    }

    private void loadHistory() {
        history.removeAllItems();
        try { controller.requestHistory(studentId).forEach(history::addItem); }
        catch (RuntimeException e) { reply.setText("Could not load feedback replies."); return; }
        showReply();
    }

    private void showReply() {
        RequestHistory selected = (RequestHistory) history.getSelectedItem();
        if (selected == null) {
            reply.setText("You have no feedback requests yet.");
            return;
        }
        reply.setText("Your request:\n" + selected.request() + "\n\nStatus: " + selected.status()
            + "\n\nCommittee feedback:\n" + ("Responded".equals(selected.status())
                ? (selected.reply() == null ? "Reply unavailable." : selected.reply()) : "Awaiting committee reply."));
    }
}
