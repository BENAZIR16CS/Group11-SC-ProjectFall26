package view.student;

import controller.student.StudentDashboardController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Desktop;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import model.domain.student.Application;
import model.repository.UserStore;
import model.repository.student.ScholarshipDataStore;
import view.shared.Sidebar;
import view.shared.Theme;

/** A compact, student-scoped view of the application workflow. */
public class TrackApplicationFrame extends JFrame {
    private static final Color GREEN = new Color(5, 150, 105);
    private static final Color BLUE = new Color(36, 107, 158);
    private static final Color AMBER = new Color(217, 119, 6);
    private static final Color RED = new Color(185, 28, 28);
    private static final Color BORDER = new Color(210, 220, 230);

    private final ScholarshipDataStore dataStore;
    private final String studentId;
    private final JPanel content = new JPanel(new BorderLayout(0, 18));
    private final JLabel messageLabel = new JLabel("Loading your applications...");
    private final JLabel studentNameLabel = new JLabel(" ");
    private final JLabel studentIdLabel = new JLabel(" ");
    private final JLabel applicationIdLabel = new JLabel(" ");
    private final JLabel scholarshipLabel = new JLabel(" ");
    private final JLabel submittedLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");
    private final JTextArea updateLabel = new JTextArea(3, 48);
    private final JTextArea remarksLabel = new JTextArea(3, 48);
    private final JTextArea interviewDetailsLabel = new JTextArea(3, 48);
    private final JButton joinInterviewButton = new JButton("Join interview");
    private final StatusProgress progress = new StatusProgress();
    private final Timer interviewRefreshTimer;
    private Application displayedApplication;

    public TrackApplicationFrame() {
        this(ScholarshipDataStore.getInstance(), UserStore.currentUser == null ? "" : UserStore.currentUser.studentId);
    }

    public TrackApplicationFrame(ScholarshipDataStore dataStore, String loggedInStudentId) {
        this.dataStore = dataStore == null ? ScholarshipDataStore.getInstance() : dataStore;
        this.studentId = loggedInStudentId == null ? "" : loggedInStudentId.trim();
        interviewRefreshTimer = new Timer(15000, event -> updateJoinButton());

        Theme.setupFrame(this, "SMS - Track Application");
        setMinimumSize(new Dimension(940, 650));
        add(Theme.systemHeader(() -> openDashboard()), BorderLayout.NORTH);
        add(Sidebar.create(true, "Track Application",
            item -> new StudentDashboardController().openOption(item, this, this.dataStore, this.studentId)), BorderLayout.WEST);
        add(buildMain(), BorderLayout.CENTER);
        loadApplications();
        interviewRefreshTimer.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent event) { interviewRefreshTimer.stop(); }
            @Override public void windowClosing(java.awt.event.WindowEvent event) { interviewRefreshTimer.stop(); }
        });
        setVisible(true);
    }

    private JPanel buildMain() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Track your application");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        JLabel subtitle = new JLabel("See the latest stage and update recorded by the Scholarship Committee.");
        subtitle.setFont(Theme.INPUT_FONT);
        subtitle.setForeground(Theme.TEXT_MUTED);
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(5));
        titleBlock.add(subtitle);
        heading.add(titleBlock, BorderLayout.CENTER);
        javax.swing.JButton refresh = new javax.swing.JButton("Refresh status");
        Theme.styleButton(refresh);
        refresh.addActionListener(event -> loadApplications());
        heading.add(refresh, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private void loadApplications() {
        displayedApplication = null;
        if (studentId.isBlank()) {
            showEmpty("Your student account is not available. Please log in again.");
            return;
        }
        messageLabel.setText("Loading your latest application status...");
        showEmpty("Loading your applications from MySQL...");
        new SwingWorker<List<Application>, Void>() {
            @Override protected List<Application> doInBackground() {
                return dataStore.findApplicationsForStudent(studentId, null);
            }

            @Override protected void done() {
                try {
                    showApplications(get());
                } catch (Exception error) {
                    showEmpty("Could not load your application from MySQL. Check that the MySQL service is running, then try again.");
                }
            }
        }.execute();
    }

    private void showApplications(List<Application> applications) {
            if (applications.isEmpty()) {
                showEmpty("No applications found yet. Browse available scholarships and submit an application to start tracking.");
                return;
            }
            String studentName = applications.get(0).getStudentName();
            studentNameLabel.setText(valueOr(studentName, "Student"));
            studentIdLabel.setText(studentId);
            content.removeAll();
            JPanel centered = new JPanel(new java.awt.GridBagLayout());
            centered.setOpaque(false);
            int trackingWidth = Math.min(1320, Math.max(560, getWidth() - 350));
            JPanel trackingCard = buildTrackingCard(trackingWidth);
            trackingCard.setPreferredSize(new Dimension(trackingWidth, 680));
            trackingCard.setMaximumSize(new Dimension(1320, 900));
            centered.add(trackingCard);
            content.add(centered, BorderLayout.CENTER);
            content.revalidate();
            content.repaint();
            showApplication(applications.get(0));
            messageLabel.setText(applications.size() == 1 ? "Your application" : "Showing your latest application");
    }

    private JPanel buildTrackingCard(int trackingWidth) {
        JPanel card = new view.shared.RoundedPanel(new BorderLayout(0, 20), Color.WHITE,
            BORDER, 18, new java.awt.Insets(24, 28, 24, 28));

        JPanel identity = new JPanel(new BorderLayout(8, 8));
        identity.setOpaque(false);
        JPanel nameBlock = new JPanel();
        nameBlock.setOpaque(false);
        nameBlock.setLayout(new BoxLayout(nameBlock, BoxLayout.Y_AXIS));
        studentNameLabel.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 22));
        studentNameLabel.setForeground(Theme.PRIMARY);
        studentIdLabel.setFont(Theme.INPUT_FONT);
        studentIdLabel.setForeground(Theme.TEXT_MUTED);
        nameBlock.add(studentNameLabel);
        nameBlock.add(Box.createVerticalStrut(4));
        nameBlock.add(studentIdLabel);
        identity.add(nameBlock, BorderLayout.WEST);

        card.add(identity, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel progressTitle = new JLabel("Application progress");
        progressTitle.setFont(Theme.LABEL_FONT);
        progressTitle.setForeground(Theme.TEXT_MAIN);
        JPanel progressBlock = new JPanel();
        progressBlock.setOpaque(false);
        progressBlock.setLayout(new BoxLayout(progressBlock, BoxLayout.Y_AXIS));
        progressTitle.setAlignmentX(CENTER_ALIGNMENT);
        progressBlock.add(progressTitle);
        progressBlock.add(Box.createVerticalStrut(8));
        int progressWidth = Math.max(440, Math.min(900, getWidth() - 500));
        progress.setPreferredSize(new Dimension(progressWidth, 86));
        progress.setMinimumSize(new Dimension(Math.min(440, progressWidth), 86));
        progress.setMaximumSize(new Dimension(1100, 86));
        progress.setAlignmentX(CENTER_ALIGNMENT);
        progressBlock.add(progress);
        JPanel progressCenter = new JPanel(new java.awt.GridBagLayout());
        progressCenter.setOpaque(false);
        progressCenter.add(progressBlock);
        body.add(progressCenter);
        body.add(Box.createVerticalStrut(20));

        JPanel summary = new JPanel(new java.awt.GridLayout(1, 3, 14, 0));
        summary.setOpaque(false);
        summary.add(infoTile("Application ID", applicationIdLabel));
        summary.add(infoTile("Scholarship", scholarshipLabel));
        summary.add(infoTile("Submitted", submittedLabel));
        body.add(summary);
        body.add(Box.createVerticalStrut(24));

        JPanel update = new view.shared.RoundedPanel(null, new Color(247, 250, 252),
            BORDER, 14, new java.awt.Insets(16, 18, 16, 18));
        update.setLayout(new BoxLayout(update, BoxLayout.Y_AXIS));
        int updateWidth = Math.max(420, Math.min(680, trackingWidth - 88));
        Dimension updateSize = new Dimension(updateWidth, 310);
        update.setPreferredSize(updateSize);
        update.setMinimumSize(new Dimension(Math.min(420, updateWidth), 250));
        update.setMaximumSize(updateSize);
        update.setAlignmentX(CENTER_ALIGNMENT);
        JLabel updateHeading = new JLabel("Latest update");
        updateHeading.setFont(Theme.LABEL_FONT);
        updateHeading.setForeground(Theme.TEXT_MAIN);
        updateHeading.setAlignmentX(LEFT_ALIGNMENT);
        statusLabel.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 16));
        statusLabel.setAlignmentX(LEFT_ALIGNMENT);
        styleUpdateText(updateLabel, Theme.TEXT_MAIN);
        styleUpdateText(remarksLabel, Theme.TEXT_MUTED);
        styleUpdateText(interviewDetailsLabel, Theme.TEXT_MAIN);
        joinInterviewButton.setFont(Theme.BUTTON_FONT);
        Theme.styleButton(joinInterviewButton);
        joinInterviewButton.setEnabled(false);
        joinInterviewButton.addActionListener(event -> openInterviewLink());
        update.add(updateHeading);
        update.add(Box.createVerticalStrut(7));
        update.add(statusLabel);
        update.add(Box.createVerticalStrut(6));
        update.add(updateLabel);
        update.add(Box.createVerticalStrut(5));
        update.add(remarksLabel);
        update.add(Box.createVerticalStrut(8));
        update.add(interviewDetailsLabel);
        update.add(Box.createVerticalStrut(8));
        JPanel joinRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        joinRow.setOpaque(false);
        joinRow.add(joinInterviewButton);
        update.add(joinRow);
        body.add(update);
        card.add(body, BorderLayout.CENTER);

        messageLabel.setFont(Theme.INPUT_FONT);
        messageLabel.setForeground(Theme.TEXT_MUTED);
        card.add(messageLabel, BorderLayout.SOUTH);
        return card;
    }

    private void styleUpdateText(JTextArea text, Color color) {
        text.setFont(Theme.INPUT_FONT);
        text.setForeground(color);
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBorder(BorderFactory.createEmptyBorder());
        text.setAlignmentX(LEFT_ALIGNMENT);
        text.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
    }

    private JPanel infoTile(String title, JLabel value) {
        JPanel tile = new view.shared.RoundedPanel(null, new Color(248, 250, 252),
            BORDER, 12, new java.awt.Insets(12, 14, 12, 14));
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setFont(new Font(Theme.FONT_NAME, Font.PLAIN, 12));
        label.setForeground(Theme.TEXT_MUTED);
        value.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 14));
        value.setForeground(Theme.TEXT_MAIN);
        tile.add(label);
        tile.add(Box.createVerticalStrut(6));
        tile.add(value);
        return tile;
    }

    private void showApplication(Application application) {
        if (application == null) return;
        displayedApplication = application;
        applicationIdLabel.setText(application.getApplicationNumber());
        scholarshipLabel.setText(valueOr(application.getScholarshipName(), "Scholarship"));
        submittedLabel.setText(valueOr(application.getSubmissionDate(), "—"));
        statusLabel.setText(valueOr(application.getStatus(), "Pending"));
        int stage = trackingStage(application);
        Color stateColor = "Rejected".equalsIgnoreCase(application.getStatus()) ? RED
            : ("Approved".equalsIgnoreCase(application.getStatus()) || "Selected".equalsIgnoreCase(application.getStatus())) ? GREEN
            : ("Incomplete".equalsIgnoreCase(application.getStatus()) || "Needs Clarification".equalsIgnoreCase(application.getStatus())) ? AMBER : BLUE;
        statusLabel.setForeground(stateColor);
        progress.setStage(stage, stateColor, "Rejected".equalsIgnoreCase(application.getStatus()));
        updateLabel.setText(statusDescription(application));
        String notes = application.getTrackingRemarks();
        boolean returned = "Incomplete".equalsIgnoreCase(application.getStatus())
            || "Needs Clarification".equalsIgnoreCase(application.getStatus())
            || "Needs Correction".equalsIgnoreCase(application.getStatus());
        remarksLabel.setText(notes == null || notes.isBlank()
            ? (returned ? "The committee has not added a correction note yet." : "No additional committee remarks have been added.")
            : (returned ? "Reason for return: " : "Committee remarks: ") + notes);
        if (application.getInterviewStartsAt() != null) {
            DateTimeFormatter format = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy 'at' h:mm a");
            interviewDetailsLabel.setText("Your interview is scheduled for " + application.getInterviewStartsAt().format(format)
                + (application.getInterviewEndsAt() == null ? "" : " – " + application.getInterviewEndsAt().format(DateTimeFormatter.ofPattern("h:mm a")))
                + ". Join at the scheduled time using the button below.");
            interviewDetailsLabel.setVisible(true);
        } else {
            interviewDetailsLabel.setText(" ");
            interviewDetailsLabel.setVisible(false);
        }
        joinInterviewButton.setVisible(application.getInterviewStartsAt() != null);
        updateJoinButton();
        messageLabel.setText("Last updated: " + valueOr(application.getLastUpdated(), application.getSubmissionDate()));
    }

    private String statusDescription(Application application) {
        String status = application.getStatus();
        if (application.getInterviewStartsAt() != null && !isFinalDecision(status)) {
            return "Your documents are verified and the committee has scheduled your interview.";
        }
        if ("Approved".equalsIgnoreCase(status) || "Selected".equalsIgnoreCase(status)) return "Your application has been selected. The committee has completed its review.";
        if ("Rejected".equalsIgnoreCase(status)) return "The committee has finalized its decision. Review the remarks below for the outcome details.";
        if ("Incomplete".equalsIgnoreCase(status) || "Needs Correction".equalsIgnoreCase(status)) return "Your application was returned for correction. Please review the committee's reason below and provide the requested corrections.";
        if ("Needs Clarification".equalsIgnoreCase(status)) return "The committee has requested clarification. Read the reason below and respond to the requested points.";
        if ("Verified".equalsIgnoreCase(status)) return "Your documents have been verified. The application is now moving through committee review.";
        return "Your application has been received and is waiting for the Scholarship Committee to review it.";
    }

    private int trackingStage(Application application) {
        if (isFinalDecision(application.getStatus())) return 4;
        if (application.getInterviewStartsAt() != null) return 3;
        if ("Verified".equalsIgnoreCase(application.getStatus()) || "Completed".equalsIgnoreCase(application.getStatus())
                || "Under Review".equalsIgnoreCase(application.getStatus())) return 2;
        return 1;
    }

    private boolean isFinalDecision(String status) {
        return "Approved".equalsIgnoreCase(status) || "Selected".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)
            || "Not Approved".equalsIgnoreCase(status);
    }

    private void updateJoinButton() {
        Application application = displayedApplication;
        if (application == null || application.getInterviewStartsAt() == null) {
            joinInterviewButton.setEnabled(false);
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = application.getInterviewStartsAt();
        LocalDateTime end = application.getInterviewEndsAt();
        joinInterviewButton.setEnabled(!application.getInterviewLink().isBlank()
            && !now.isBefore(start) && (end == null || now.isBefore(end)));
        if (now.isBefore(start)) {
            joinInterviewButton.setToolTipText("This button will be enabled when the interview starts.");
        } else if (end != null && !now.isBefore(end)) {
            joinInterviewButton.setToolTipText("The scheduled interview time has ended.");
        } else {
            joinInterviewButton.setToolTipText("Join your scheduled interview.");
        }
    }

    private void openInterviewLink() {
        updateJoinButton();
        if (!joinInterviewButton.isEnabled() || displayedApplication == null) return;
        try {
            Desktop.getDesktop().browse(URI.create(displayedApplication.getInterviewLink()));
        } catch (Exception error) {
            JOptionPane.showMessageDialog(this, "Could not open the interview link. Copy this link into your browser:\n"
                + displayedApplication.getInterviewLink(), "Interview Link", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showEmpty(String message) {
        content.removeAll();
        JPanel empty = new view.shared.RoundedPanel(new BorderLayout(), Color.WHITE,
            BORDER, 18, new java.awt.Insets(30, 34, 30, 34));
        JLabel name = new JLabel(UserStore.currentUser == null ? "Student" : UserStore.currentUser.name);
        name.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 22));
        name.setForeground(Theme.PRIMARY);
        JLabel id = new JLabel(studentId.isBlank() ? "" : studentId);
        id.setFont(Theme.INPUT_FONT);
        id.setForeground(Theme.TEXT_MUTED);
        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
        identity.add(name);
        identity.add(Box.createVerticalStrut(4));
        identity.add(id);
        JLabel emptyMessage = new JLabel("<html><div style='width:650px'>" + escapeHtml(message) + "</div></html>");
        emptyMessage.setFont(Theme.INPUT_FONT);
        emptyMessage.setForeground(Theme.TEXT_MUTED);
        empty.add(identity, BorderLayout.NORTH);
        empty.add(emptyMessage, BorderLayout.CENTER);
        content.add(empty, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    private void openDashboard() {
        new StudentDashboard();
        dispose();
    }

    private static String valueOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Four-step horizontal progress bar sized to the available panel width. */
    private static final class StatusProgress extends JPanel {
        private final String[] labels = {"Submitted", "Verified", "Interview scheduled", "Final decision"};
        private int stage = 1;
        private Color stateColor = BLUE;
        private boolean rejected;

        StatusProgress() {
            setOpaque(false);
            setPreferredSize(new Dimension(760, 104));
            setMinimumSize(new Dimension(560, 104));
        }

        void setStage(int stage, Color stateColor, boolean rejected) {
            this.stage = Math.max(1, Math.min(4, stage));
            this.stateColor = stateColor;
            this.rejected = rejected;
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 42;
            int right = getWidth() - 42;
            int y = 28;
            int gap = (right - left) / (labels.length - 1);
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(222, 230, 237));
            g.drawLine(left, y, right, y);
            g.setColor(rejected ? RED : stateColor);
            g.drawLine(left, y, left + gap * (stage - 1), y);
            for (int i = 0; i < labels.length; i++) {
                int x = left + gap * i;
                boolean complete = i < stage - 1 || (i == 3 && stage == 4 && !rejected);
                boolean active = i == stage - 1;
                g.setColor(complete ? GREEN : active ? (rejected ? RED : stateColor) : new Color(220, 228, 236));
                g.fillOval(x - 11, y - 11, 22, 22);
                if (active) {
                    g.setColor(Color.WHITE);
                    g.fillOval(x - 4, y - 4, 8, 8);
                }
                g.setFont(new Font(Theme.FONT_NAME, active ? Font.BOLD : Font.PLAIN, 12));
                g.setColor(active ? Theme.TEXT_MAIN : Theme.TEXT_MUTED);
                int width = g.getFontMetrics().stringWidth(labels[i]);
                g.drawString(labels[i], x - width / 2, y + 34);
            }
            g.dispose();
        }
    }
}
