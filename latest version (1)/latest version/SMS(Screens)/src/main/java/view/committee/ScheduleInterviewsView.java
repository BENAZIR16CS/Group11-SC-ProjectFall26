package view.committee;

import controller.committee.ScheduleInterviewsController;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import view.shared.committee.CalendarDatePicker;
import view.shared.committee.SmsBaseScreenTemplate;
import view.shared.committee.Theme;
import model.domain.committee.InterviewScheduleDomain;

/** View for choosing one interview window and showing automatic applicant time slots. */
public class ScheduleInterviewsView extends SmsBaseScreenTemplate {
    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    // The combo boxes display English AM/PM text, so parsing must not depend on
    // the computer's regional language settings.
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private final ScheduleInterviewsController controller;
    private final CalendarDatePicker interviewDate = new CalendarDatePicker(LocalDate.now().plusDays(1));
    private final JComboBox<String> startTime = createDropDown(makeTimes("08:00 AM", "05:45 PM"));
    private final JComboBox<String> endTime = createDropDown(makeTimes("08:15 AM", "06:00 PM"));
    private final JCheckBox addBreak = new JCheckBox("Add committee break");
    private final JComboBox<String> breakStart = createDropDown(makeTimes("08:15 AM", "05:45 PM"));
    private final JComboBox<String> breakEnd = createDropDown(makeTimes("08:30 AM", "06:00 PM"));
    private final JButton confirmButton = createActionButton("Confirm");
    private final JButton changeButton = createActionButton("Change");
    private final JButton saveButton = createActionButton("Save Interview Schedule");
    private final JLabel message = new JLabel("Set an interview window, then confirm to allocate times.");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"APPLICATION", "STUDENT", "INTERVIEW DATE / TIME", "STATUS"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable applicantsTable = new JTable(tableModel);

    public ScheduleInterviewsView(ScheduleInterviewsController controller) {
        super("Schedule Interviews", "Schedule Interviews");
        this.controller = controller;
        // Break times need less room than the full-width start and end controls.
        breakStart.setPreferredSize(new java.awt.Dimension(125, 36));
        breakEnd.setPreferredSize(new java.awt.Dimension(125, 36));
        saveButton.setPreferredSize(new java.awt.Dimension(205, 38));
        buildScreen();
        refreshApplicants();
        confirmButton.setEnabled(false);
        showMessage("Loading verified applicants...", Theme.TEXT_MUTED);
        loadApplicantsInBackground();
    }

    /** Loads the table after screen construction so database delays do not block opening it. */
    private void loadApplicantsInBackground() {
        new javax.swing.SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.loadApplicants();
                return null;
            }

            @Override
            protected void done() {
                refreshApplicants();
                if (!controller.getDatabaseError().isEmpty()) {
                    showMessage(controller.getDatabaseError(), Theme.ERROR);
                    return;
                }
                confirmButton.setEnabled(true);
                showMessage(controller.getApplicants().isEmpty()
                        ? "No verified applications are ready to schedule."
                        : "Set an interview window, then confirm to allocate times.", Theme.TEXT_MUTED);
            }
        }.execute();
    }

    /** Builds the page inside the shared committee portal template. */
    private void buildScreen() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JLabel title = new JLabel("Schedule Interviews");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.SIDEBAR);

        JPanel titleBlock = new JPanel(new BorderLayout(0, 5));
        titleBlock.setOpaque(false);
        titleBlock.add(title, BorderLayout.NORTH);
        JLabel subtitle = new JLabel("Schedule verified applicants in equal 15-minute slots.");
        subtitle.setFont(Theme.INPUT_FONT);
        subtitle.setForeground(Theme.TEXT_MUTED);
        titleBlock.add(subtitle, BorderLayout.CENTER);
        page.add(titleBlock, BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(0, 12));
        middle.setOpaque(false);
        middle.add(buildWindowCard(), BorderLayout.NORTH);
        middle.add(buildApplicantCard(), BorderLayout.CENTER);
        page.add(middle, BorderLayout.CENTER);
        page.add(buildFooter(), BorderLayout.SOUTH);
        contentPanel.add(page, BorderLayout.CENTER);
    }

    /** Keeps all scheduling fields together and places Confirm/Change on the right. */
    private JPanel buildWindowCard() {
        JPanel card = createCard("Interview Window");
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(form, c, 0, "Interview Date:", interviewDate);
        addFormRow(form, c, 1, "Window Start:", startTime);
        addFormRow(form, c, 2, "Window End:", endTime);

        JPanel breakRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        breakRow.setOpaque(false);
        breakRow.add(addBreak);
        breakRow.add(new JLabel("From"));
        breakRow.add(breakStart);
        breakRow.add(new JLabel("to"));
        breakRow.add(breakEnd);
        addFormRow(form, c, 3, "Break (optional):", breakRow);

        JPanel hintAndActions = new JPanel(new BorderLayout(8, 0));
        hintAndActions.setOpaque(false);
        JLabel hint = new JLabel("Each student gets a fixed 15-minute slot; applicants are scheduled in list order.");
        hint.setForeground(Theme.ACCENT);
        hintAndActions.add(hint, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        changeButton.setEnabled(false);
        saveButton.setEnabled(false);
        actions.add(confirmButton);
        actions.add(changeButton);
        hintAndActions.add(actions, BorderLayout.EAST);
        c.gridy = 4;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        form.add(hintAndActions, c);
        card.add(form, BorderLayout.CENTER);

        addBreak.addActionListener(event -> updateBreakControls());
        confirmButton.addActionListener(event -> confirmWindow());
        changeButton.addActionListener(event -> changeWindow());
        updateBreakControls();
        return card;
    }

    /** Displays the verified applicants and their proposed or saved interview times. */
    private JPanel buildApplicantCard() {
        JPanel card = createCard("Verified Applicants and Allocated Interview Times");
        applicantsTable.setFont(Theme.INPUT_FONT);
        applicantsTable.setRowHeight(30);
        applicantsTable.setFillsViewportHeight(true);
        applicantsTable.getTableHeader().setFont(Theme.BUTTON_FONT);
        applicantsTable.getTableHeader().setBackground(Theme.SIDEBAR);
        applicantsTable.getTableHeader().setForeground(java.awt.Color.WHITE);
        card.add(new JScrollPane(applicantsTable), BorderLayout.CENTER);
        return card;
    }

    /** Shows inline feedback and a Save button; saving does not open a confirmation popup. */
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);
        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        footer.add(message, BorderLayout.CENTER);
        JPanel saveArea = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        saveArea.setOpaque(false);
        saveArea.add(saveButton);
        footer.add(saveArea, BorderLayout.EAST);
        saveButton.addActionListener(event -> saveSchedule());
        return footer;
    }

    private void addFormRow(JPanel panel, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(createLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(field, c);
    }

    /** Sends the chosen values to the Controller before changing the visible table. */
    private void confirmWindow() {
        String error = controller.confirmWindow(interviewDate.getDate(), selectedTime(startTime),
                selectedTime(endTime), addBreak.isSelected(), selectedTime(breakStart), selectedTime(breakEnd));
        if (error != null) {
            showMessage(error, Theme.ERROR);
            return;
        }
        setWindowControlsEnabled(false);
        confirmButton.setEnabled(false);
        changeButton.setEnabled(true);
        saveButton.setEnabled(true);
        refreshApplicants();
        showMessage("Times allocated in list order. Review the list, then save the schedule.", Theme.SUCCESS);
    }

    /** Unlocks the fields and clears the unsaved proposed schedule. */
    private void changeWindow() {
        controller.changeWindow();
        setWindowControlsEnabled(true);
        confirmButton.setEnabled(true);
        changeButton.setEnabled(false);
        saveButton.setEnabled(false);
        refreshApplicants();
        showMessage("Change the interview window and confirm again.", Theme.TEXT_MUTED);
    }

    /** Saves the confirmed allocation and reports the result in the footer. */
    private void saveSchedule() {
        String error = controller.saveSchedule();
        if (error != null) {
            showMessage(error, Theme.ERROR);
            return;
        }
        refreshApplicants();
        setWindowControlsEnabled(false);
        confirmButton.setEnabled(false);
        changeButton.setEnabled(false);
        saveButton.setEnabled(false);
        showMessage("Saved. Interview times have been assigned to the verified applicants.", Theme.SUCCESS);
    }

    /** Rebuilds the rows from Domain data so the table reflects current schedule state. */
    private void refreshApplicants() {
        tableModel.setRowCount(0);
        for (int i = 0; i < controller.getApplicants().size(); i++) {
            InterviewScheduleDomain record = controller.getApplicants().get(i);
            LocalDateTime time = record.getInterviewStart();
            if (controller.isScheduleConfirmed()) time = controller.getProposedTimes().get(i);
            String status = time == null ? record.getStatus()
                    : ("Scheduled".equals(record.getStatus()) ? "Scheduled" : "Ready to Save");
            tableModel.addRow(new Object[]{record.getApplication().getApplicationNumber(),
                    record.getApplication().getStudent().getFullName(),
                    time == null ? "—" : time.format(SLOT_FORMAT), status});
        }
    }

    private void updateBreakControls() {
        breakStart.setEnabled(addBreak.isSelected());
        breakEnd.setEnabled(addBreak.isSelected());
    }

    private void setWindowControlsEnabled(boolean enabled) {
        interviewDate.setEnabled(enabled);
        startTime.setEnabled(enabled);
        endTime.setEnabled(enabled);
        addBreak.setEnabled(enabled);
        updateBreakControls();
    }

    private LocalTime selectedTime(JComboBox<String> combo) {
        Object value = combo.getSelectedItem();
        return value == null ? null : LocalTime.parse(value.toString(), TIME_FORMAT);
    }

    private void showMessage(String text, java.awt.Color color) {
        message.setText(text);
        message.setForeground(color);
    }

    /** Creates selectable 15-minute clock values so users do not type times manually. */
    private static String[] makeTimes(String first, String last) {
        LocalTime from = LocalTime.parse(first, TIME_FORMAT);
        LocalTime to = LocalTime.parse(last, TIME_FORMAT);
        List<String> values = new ArrayList<>();
        for (LocalTime time = from; !time.isAfter(to); time = time.plusMinutes(15)) {
            values.add(time.format(TIME_FORMAT));
        }
        return values.toArray(new String[0]);
    }
}
