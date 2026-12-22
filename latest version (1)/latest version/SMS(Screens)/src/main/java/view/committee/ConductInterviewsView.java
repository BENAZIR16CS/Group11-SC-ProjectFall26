package view.committee;

import controller.committee.ConductInterviewsController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import view.shared.committee.SmsBaseScreenTemplate;
import view.shared.committee.Theme;
import view.shared.PlaceholderTextArea;
import model.domain.committee.InterviewScheduleDomain;

/** View for the scheduled interview roster, meeting preview, and assessment form. */
public class ConductInterviewsView extends SmsBaseScreenTemplate {
    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    private final ConductInterviewsController controller;
    private final JComboBox<String> statusFilter = createDropDown(
            "All statuses", "Scheduled", "In Progress", "Interview Taken", "Absent / Not Joined");
    private final JComboBox<Integer> topScoresFilter = new JComboBox<>();
    private final JLabel scheduledCount = new JLabel("0");
    private final JLabel completedCount = new JLabel("0");
    private final JLabel absentCount = new JLabel("0");
    private final JLabel summary = new JLabel("Select a scheduled row to launch its interview.");
    private final JLabel message = new JLabel("Select a scheduled interview to begin.");
    private final JButton actionButton = createActionButton("Launch Interview");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"STUDENT / APPLICATION", "INTERVIEW DATE AND TIME", "STATUS", "SCORE"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable interviewTable = new JTable(tableModel);
    private List<InterviewScheduleDomain> visibleInterviews = new ArrayList<>();
    private int hoveredRow = -1;

    public ConductInterviewsView(ConductInterviewsController controller) {
        super("Conduct Interviews", "Conduct Interviews");
        this.controller = controller;
        Theme.styleCombo(topScoresFilter);
        buildScreen();
        refreshTable();
        if (!controller.getDatabaseError().isEmpty()) showMessage(controller.getDatabaseError(), Theme.ERROR);
    }

    /** Builds the roster in the same shared portal template as the other use cases. */
    private void buildScreen() {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        JPanel upper = new JPanel(new BorderLayout(0, 13));
        upper.setOpaque(false);
        upper.add(buildHeading(), BorderLayout.NORTH);
        upper.add(buildCounts(), BorderLayout.CENTER);
        upper.add(buildToolbar(), BorderLayout.SOUTH);
        page.add(upper, BorderLayout.NORTH);

        page.add(buildRoster(), BorderLayout.CENTER);
        page.add(buildFooter(), BorderLayout.SOUTH);
        contentPanel.add(page, BorderLayout.CENTER);
    }

    private JPanel buildHeading() {
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Conduct Interviews");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.SIDEBAR);
        JLabel subtitle = new JLabel("Launch a scheduled interview, then record attendance and scores.");
        subtitle.setFont(Theme.INPUT_FONT);
        subtitle.setForeground(Theme.TEXT_MUTED);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        return heading;
    }

    /** Shows live counts so the committee member can see which interviews remain. */
    private JPanel buildCounts() {
        JPanel counts = new JPanel(new java.awt.GridLayout(1, 3, 12, 0));
        counts.setOpaque(false);
        counts.add(metricCard("UPCOMING / SCHEDULED", scheduledCount, Theme.ACCENT));
        counts.add(metricCard("INTERVIEW TAKEN", completedCount, Theme.SUCCESS));
        counts.add(metricCard("ABSENT / NOT JOINED", absentCount, Theme.ERROR));
        counts.setPreferredSize(new Dimension(0, 74));
        return counts;
    }

    private JPanel metricCard(String heading, JLabel number, Color color) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(8, 0));
        JPanel labels = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        labels.setOpaque(false);
        JLabel title = new JLabel(heading);
        title.setFont(Theme.LABEL_FONT.deriveFont(10f));
        title.setForeground(Theme.TEXT_MUTED);
        number.setFont(Theme.TITLE_FONT);
        number.setForeground(color);
        labels.add(title);
        labels.add(number);
        JLabel dot = new JLabel("●");
        dot.setForeground(color);
        dot.setFont(Theme.HEADING_FONT);
        card.add(labels, BorderLayout.CENTER);
        card.add(dot, BorderLayout.EAST);
        return card;
    }

    /** Status and score controls filter the interview roster. */
    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        statusFilter.setPreferredSize(new Dimension(175, 36));
        JLabel topLabel = new JLabel("Filter Top Scores");
        topLabel.setForeground(Theme.TEXT_MUTED);
        topLabel.setFont(Theme.INPUT_FONT);
        topScoresFilter.addItem(0);
        for (int i = 1; i <= 100; i++) topScoresFilter.addItem(i);
        topScoresFilter.setPreferredSize(new Dimension(75, 36));
        topScoresFilter.setToolTipText("0 shows the complete list; 1–100 shows that many top scores after all interviews are assessed");
        topScoresFilter.setEnabled(controller.allAssessed());
        toolbar.add(statusFilter);
        toolbar.add(topLabel);
        toolbar.add(topScoresFilter);

        statusFilter.addActionListener(event -> refreshTable());
        topScoresFilter.addActionListener(event -> refreshTable());
        return toolbar;
    }

    /** Displays the four requested columns and gives a light hover highlight to rows. */
    private JPanel buildRoster() {
        JPanel card = createCard("Interview Roster");
        interviewTable.setFont(Theme.INPUT_FONT);
        interviewTable.setRowHeight(43);
        interviewTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        interviewTable.setAutoCreateRowSorter(true);
        interviewTable.setFillsViewportHeight(true);
        interviewTable.setShowVerticalLines(false);
        interviewTable.setGridColor(Theme.BORDER);
        interviewTable.getTableHeader().setFont(Theme.BUTTON_FONT);
        interviewTable.getTableHeader().setBackground(Theme.SIDEBAR);
        interviewTable.getTableHeader().setForeground(Color.WHITE);
        interviewTable.getTableHeader().setReorderingAllowed(false);
        interviewTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        interviewTable.setDefaultRenderer(Object.class, new RosterCellRenderer());
        interviewTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) updateSelectedRow();
        });
        interviewTable.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = interviewTable.rowAtPoint(event.getPoint());
                if (hoveredRow != row) { hoveredRow = row; interviewTable.repaint(); }
            }
        });
        interviewTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseExited(java.awt.event.MouseEvent event) { hoveredRow = -1; interviewTable.repaint(); }
        });
        JScrollPane scroll = new JScrollPane(interviewTable);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    /** The roster action changes to Send Mail after every interview has a recorded result. */
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        summary.setFont(Theme.INPUT_FONT);
        summary.setForeground(Theme.TEXT_MUTED);
        footer.add(summary, BorderLayout.CENTER);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(actionButton);
        footer.add(right, BorderLayout.EAST);
        actionButton.setEnabled(false);
        actionButton.addActionListener(event -> performMainAction());
        JPanel messageBar = new JPanel(new BorderLayout());
        messageBar.setBackground(Color.WHITE);
        messageBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        messageBar.add(message, BorderLayout.CENTER);
        JPanel combined = new JPanel(new BorderLayout());
        combined.setOpaque(false);
        combined.add(footer, BorderLayout.CENTER);
        combined.add(messageBar, BorderLayout.SOUTH);
        return combined;
    }

    private void refreshTable() {
        int topCount = (Integer) topScoresFilter.getSelectedItem();
        visibleInterviews = controller.getVisibleInterviews("",
                String.valueOf(statusFilter.getSelectedItem()), topCount);
        tableModel.setRowCount(0);
        for (InterviewScheduleDomain interview : visibleInterviews) {
            String student = "<html><div style='text-align:center'><b>"
                    + interview.getApplication().getStudent().getFullName() + "</b><br><font color='#647787'>"
                    + interview.getApplication().getApplicationNumber() + "</font></div></html>";
            LocalDateTime slot = interview.getInterviewStart();
            String dateTime = slot == null ? "—" : slot.format(SLOT_FORMAT);
            Double score = interview.getAverageScore();
            String visibleStatus = "Selected".equals(interview.getApplication().getStatus())
                    || "Rejected".equals(interview.getApplication().getStatus())
                ? interview.getApplication().getStatus() : interview.getStatus();
            tableModel.addRow(new Object[]{student, dateTime, visibleStatus,
                    score == null ? "—" : String.format("%.2f / 10", score)});
        }
        scheduledCount.setText(String.valueOf(controller.count("Scheduled") + controller.count("In Progress")));
        completedCount.setText(String.valueOf(controller.count("Interview Taken")));
        absentCount.setText(String.valueOf(controller.count("Absent / Not Joined")));
        boolean allAssessed = controller.allAssessed();
        topScoresFilter.setEnabled(allAssessed);
        actionButton.setText(allAssessed ? "Finalize Decisions" : "Launch Interview");
        actionButton.setEnabled(allAssessed ? !controller.getInterviews().isEmpty()
                : getSelectedInterview() != null && "Scheduled".equals(getSelectedInterview().getStatus()));
        if (!allAssessed && interviewTable.getSelectedRow() == -1) {
            summary.setText("Select a scheduled row to launch its interview.");
        }
    }

    private void updateSelectedRow() {
        InterviewScheduleDomain selected = getSelectedInterview();
        if (selected == null) {
            actionButton.setEnabled(controller.allAssessed() && !controller.getInterviews().isEmpty());
            summary.setText("Select a scheduled row to launch its interview.");
            return;
        }
        if (controller.allAssessed()) {
            actionButton.setEnabled(!controller.getInterviews().isEmpty());
            summary.setText("All interviews are assessed. Choose a top-score count, then finalize the decisions.");
        } else if ("Scheduled".equals(selected.getStatus())) {
            actionButton.setEnabled(true);
            summary.setText(selected.getApplication().getStudent().getFullName() + "  ·  "
                    + selected.getApplication().getApplicationNumber() + "  ·  "
                    + selected.getInterviewStart().format(SLOT_FORMAT));
        } else {
            actionButton.setEnabled(false);
            summary.setText(selected.getStatus() + "  ·  This interview is already in progress or assessed.");
        }
    }

    private InterviewScheduleDomain getSelectedInterview() {
        int selectedRow = interviewTable.getSelectedRow();
        if (selectedRow < 0) return null;
        int modelRow = interviewTable.convertRowIndexToModel(selectedRow);
        return modelRow < visibleInterviews.size() ? visibleInterviews.get(modelRow) : null;
    }

    private void performMainAction() {
        if (controller.allAssessed()) {
            int topCount = (Integer) topScoresFilter.getSelectedItem();
            if (topCount < 1) {
                showMessage("Choose the number of top students to select first.", Theme.ERROR);
                return;
            }
            int confirmation = JOptionPane.showConfirmDialog(this,
                    "Save final decisions using the top " + topCount + " students?",
                    "Confirm final decisions", JOptionPane.YES_NO_OPTION);
            if (confirmation != JOptionPane.YES_OPTION) return;
            String result = controller.prepareSelectionNotice(topCount);
            if (result.startsWith("Final decisions saved")) {
                JOptionPane.showMessageDialog(this, result, "Selection results finalized",
                        JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                showMessage(result, Theme.ERROR);
            }
            return;
        }
        InterviewScheduleDomain selected = getSelectedInterview();
        String error = controller.startInterview(selected);
        if (error != null) {
            showMessage(error, Theme.ERROR);
            refreshTable();
            return;
        }
        refreshTable();
        showMeetingRoom(selected);
    }

    /** Presents a simple meeting preview; ending it opens the assessment dialog. */
    private void showMeetingRoom(InterviewScheduleDomain interview) {
        JDialog meeting = new JDialog(this, "Online Interview", true);
        meeting.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        meeting.setLayout(new BorderLayout(12, 12));
        JPanel stage = new JPanel(new java.awt.GridLayout(3, 1, 0, 12));
        stage.setBackground(new Color(23, 31, 50));
        stage.setBorder(BorderFactory.createEmptyBorder(50, 25, 50, 25));
        JLabel initials = new JLabel(initialsFor(interview.getApplication().getStudent().getFullName()), SwingConstants.CENTER);
        initials.setForeground(Color.WHITE);
        initials.setFont(Theme.TITLE_FONT.deriveFont(38f));
        JLabel student = new JLabel(interview.getApplication().getStudent().getFullName(), SwingConstants.CENTER);
        student.setForeground(Color.WHITE);
        student.setFont(Theme.HEADING_FONT);
        JLabel details = new JLabel(interview.getApplication().getApplicationNumber() + "  ·  "
                + interview.getInterviewStart().format(SLOT_FORMAT), SwingConstants.CENTER);
        details.setForeground(new Color(205, 216, 228));
        stage.add(initials);
        stage.add(student);
        stage.add(details);
        meeting.add(stage, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        JButton end = createActionButton("End Interview");
        end.setPreferredSize(new Dimension(160, 38));
        bottom.add(end);
        meeting.add(bottom, BorderLayout.SOUTH);
        boolean[] endedByCommittee = {false};
        end.addActionListener(event -> {
            endedByCommittee[0] = true;
            meeting.dispose();
            openAssessment(interview);
        });
        meeting.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent event) {
                if (!endedByCommittee[0] && "In Progress".equals(interview.getStatus())) {
                    controller.cancelInterview(interview);
                    refreshTable();
                    showMessage("Interview closed before ending. It is available to launch again.", Theme.TEXT_MUTED);
                }
            }
        });
        meeting.setSize(620, 430);
        meeting.setLocationRelativeTo(this);
        meeting.setVisible(true);
    }

    /** Collects the committee assessment and shows validation beside the relevant form. */
    private void openAssessment(InterviewScheduleDomain interview) {
        JDialog dialog = new JDialog(this, "Interview Assessment", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        boolean[] assessmentSaved = {false};
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent event) {
                // Closing the dialog with its window button should not leave an interview stuck In Progress.
                if (!assessmentSaved[0] && "In Progress".equals(interview.getStatus())) {
                    controller.cancelInterview(interview);
                    refreshTable();
                }
            }
        });
        JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.insets = new java.awt.Insets(7, 8, 7, 8);
        c.anchor = java.awt.GridBagConstraints.WEST;
        c.fill = java.awt.GridBagConstraints.HORIZONTAL;
        addAssessmentRow(form, c, 0, "Student Name:", new JLabel(interview.getApplication().getStudent().getFullName()));
        addAssessmentRow(form, c, 1, "Application Number:", new JLabel(interview.getApplication().getApplicationNumber()));
        addAssessmentRow(form, c, 2, "Interview Date and Time:", new JLabel(interview.getInterviewStart().format(SLOT_FORMAT)));

        JRadioButton present = new JRadioButton("Present", true);
        JRadioButton absent = new JRadioButton("Absent / Not Joined");
        present.setBackground(Color.WHITE);
        absent.setBackground(Color.WHITE);
        ButtonGroup attendance = new ButtonGroup();
        attendance.add(present);
        attendance.add(absent);
        JPanel attendanceChoices = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        attendanceChoices.setOpaque(false);
        attendanceChoices.add(present);
        attendanceChoices.add(absent);
        addAssessmentRow(form, c, 3, "Attendance:", attendanceChoices);

        String[] criteria = {"Subject Knowledge (0–10):", "Communication (0–10):", "Problem Solving (0–10):"};
        JSpinner[] scores = new JSpinner[3];
        JLabel average = new JLabel("0.00 / 10");
        for (int i = 0; i < scores.length; i++) {
            scores[i] = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
            scores[i].setPreferredSize(new Dimension(320, 36));
            ((JSpinner.DefaultEditor) scores[i].getEditor()).getTextField().setEditable(false);
            final int index = i;
            scores[i].addChangeListener(event -> updateAverage(scores, average, absent.isSelected()));
            addAssessmentRow(form, c, 4 + i, criteria[index], scores[i]);
        }
        addAssessmentRow(form, c, 7, "Calculated Average:", average);
        JTextArea notes = new PlaceholderTextArea(3, 25, "Record interview observations for the committee.");
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setFont(Theme.INPUT_FONT);
        addAssessmentRow(form, c, 8, "Committee-only Notes:", new JScrollPane(notes));
        JTextArea studentRemarks = new PlaceholderTextArea(3, 25, "Write remarks that will be shared with the student.");
        studentRemarks.setLineWrap(true);
        studentRemarks.setWrapStyleWord(true);
        studentRemarks.setFont(Theme.INPUT_FONT);
        addAssessmentRow(form, c, 9, "Remarks for Student (optional):", new JScrollPane(studentRemarks));
        JLabel inlineError = new JLabel(" ");
        inlineError.setForeground(Theme.ERROR);
        inlineError.setFont(Theme.INPUT_FONT.deriveFont(12f));
        c.gridx = 1; c.gridy = 10; c.weightx = 1;
        form.add(inlineError, c);

        present.addActionListener(event -> {
            setScoreControls(scores, true);
            updateAverage(scores, average, false);
            inlineError.setText(" ");
        });
        absent.addActionListener(event -> {
            for (JSpinner score : scores) score.setValue(0);
            setScoreControls(scores, false);
            updateAverage(scores, average, true);
            inlineError.setText("Absent students are saved with zero scores.");
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        JButton cancel = new JButton("Cancel");
        JButton save = createActionButton("Save Assessment");
        buttons.add(cancel);
        buttons.add(save);
        cancel.addActionListener(event -> {
            dialog.dispose();
            controller.cancelInterview(interview);
            refreshTable();
            showMessage("Assessment cancelled. The interview is available to launch again.", Theme.TEXT_MUTED);
        });
        save.addActionListener(event -> {
            int[] values = { (Integer) scores[0].getValue(), (Integer) scores[1].getValue(), (Integer) scores[2].getValue() };
            String error = controller.saveAssessment(interview, present.isSelected(), values,
                    notes.getText(), studentRemarks.getText());
            if (error != null) {
                inlineError.setText(error);
                return;
            }
            assessmentSaved[0] = true;
            dialog.dispose();
            refreshTable();
            showMessage("Assessment saved. Average " + String.format("%.2f / 10", interview.getAverageScore())
                    + "  ·  Status: " + interview.getStatus(), Theme.SUCCESS);
        });

        JLabel heading = new JLabel("Interview Assessment", SwingConstants.CENTER);
        heading.setOpaque(true);
        heading.setBackground(Theme.SIDEBAR);
        heading.setForeground(Color.WHITE);
        heading.setFont(Theme.TITLE_FONT);
        heading.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        dialog.add(heading, BorderLayout.NORTH);
        dialog.add(new JScrollPane(form), BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setSize(760, 650);
        dialog.setMinimumSize(new Dimension(700, 600));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void addAssessmentRow(JPanel panel, java.awt.GridBagConstraints c,
            int row, String labelText, Component input) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        JLabel label = createLabel(labelText);
        label.setPreferredSize(new Dimension(245, 36));
        panel.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(input, c);
    }

    private void setScoreControls(JSpinner[] scores, boolean enabled) {
        for (JSpinner score : scores) score.setEnabled(enabled);
    }

    private void updateAverage(JSpinner[] scores, JLabel average, boolean absent) {
        int total = 0;
        for (JSpinner score : scores) total += (Integer) score.getValue();
        average.setText(String.format("%.2f / 10", absent ? 0.0 : total / 3.0));
    }

    private String initialsFor(String name) {
        String[] parts = name.trim().split("\\s+");
        return parts.length == 1 ? parts[0].substring(0, 1).toUpperCase()
                : (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private final class RosterCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (selected) {
                setBackground(new Color(231, 238, 251));
                setForeground(Theme.TEXT_MAIN);
            } else {
                setBackground(row == hoveredRow ? new Color(229, 239, 248)
                        : row % 2 == 0 ? Color.WHITE : new Color(250, 251, 253));
                setForeground(Theme.TEXT_MAIN);
            }
            if (column == 2 && value != null) {
                String status = value.toString();
                setForeground("Interview Taken".equals(status) ? Theme.SUCCESS
                        : status.startsWith("Absent") ? Theme.ERROR : Theme.ACCENT);
                setFont(Theme.BUTTON_FONT.deriveFont(12f));
            } else {
                setFont(Theme.INPUT_FONT);
            }
            return this;
        }
    }

    private void showMessage(String text, Color color) {
        message.setText(text);
        message.setForeground(color);
    }
}
