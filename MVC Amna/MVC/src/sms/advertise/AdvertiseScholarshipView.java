package sms.advertise;

import sms.common.CalendarDatePicker;
import sms.common.SmsBaseScreenTemplate;
import sms.common.Theme;
import sms.domain.ScholarshipAdvertisementDomain;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** View: builds the Advertise Scholarship UI and displays Controller results. */
public final class AdvertiseScholarshipView extends SmsBaseScreenTemplate {
    private final JTextField titleField = createTextField();
    private final JComboBox<String> categoryField = createDropDown("Need Based", "Merit Based");
    private final JComboBox<String> programField = createDropDown("BS", "MS/MPhil", "Associate Degree", "PhD");
    private final JTextArea detailsField = new JTextArea(3, 24);
    private final JTextField posterField = createTextField();
    private final CalendarDatePicker opensDate = new CalendarDatePicker(LocalDate.now().plusDays(1));
    private final CalendarDatePicker deadlineDate = new CalendarDatePicker(LocalDate.now().plusDays(30));
    private final JSpinner opensTime = createTimePicker(LocalTime.of(9, 0));
    private final JSpinner deadlineTime = createTimePicker(LocalTime.of(17, 0));
    private final JLabel titleError = errorLabel(), programError = errorLabel(), detailsError = errorLabel();
    private final JLabel posterError = errorLabel(), deadlineError = errorLabel(), statusMessage = new JLabel(" ");
    private final JButton postButton = createActionButton("Post Advertisement");
    private final JButton clearButton = new JButton("Clear Form"), editButton = new JButton("Edit Selected");
    private final AdvertisementTableModel tableModel = new AdvertisementTableModel();
    private final JTable advertisementTable = new JTable(tableModel);
    private AdvertiseScholarshipController controller;
    private String editingId = "";

    /** Creates the UI and delegates button work to the Controller. */
    public AdvertiseScholarshipView() {
        super("Advertise Scholarship", "Advertise Scholarships");
        contentPanel.add(buildPage(), BorderLayout.CENTER);
        posterField.setEditable(false);
        detailsField.setFont(Theme.INPUT_FONT); detailsField.setLineWrap(true); detailsField.setWrapStyleWord(true);
        detailsField.setBorder(Theme.inputBorder());
        postButton.addActionListener(event -> { if (controller != null) controller.saveFromView(); });
        clearButton.addActionListener(event -> { if (controller != null) controller.clearForm(); });
        editButton.addActionListener(event -> { if (controller != null) controller.loadSelectedForEdit(); });
        configureTable();
    }

    public void setController(AdvertiseScholarshipController controller) { this.controller = controller; }

    /** Places the title, form, advertisement list, and inline result message. */
    private JPanel buildPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14)); page.setOpaque(false);
        JLabel heading = new JLabel("Advertise Scholarship"); heading.setFont(Theme.TITLE_FONT); heading.setForeground(Theme.SIDEBAR);
        JLabel subtitle = new JLabel("Create or update an advertisement for students."); subtitle.setForeground(Theme.TEXT_MUTED);
        JPanel titleArea = new JPanel(new BorderLayout(0, 5)); titleArea.setOpaque(false); titleArea.add(heading, BorderLayout.NORTH); titleArea.add(subtitle, BorderLayout.SOUTH);
        page.add(titleArea, BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(0, 12)); middle.setOpaque(false);
        middle.add(buildForm(), BorderLayout.NORTH);
        middle.add(buildAdvertisementList(), BorderLayout.CENTER);
        page.add(middle, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false);
        statusMessage.setFont(Theme.INPUT_FONT); statusMessage.setForeground(Theme.TEXT_MUTED); footer.add(statusMessage, BorderLayout.CENTER);
        page.add(footer, BorderLayout.SOUTH);
        return page;
    }

    /** Creates labeled fields and action buttons for one scholarship advertisement. */
    private JPanel buildForm() {
        JPanel card = createCard("Create Scholarship Advertisement");
        JPanel grid = new JPanel(new GridBagLayout()); grid.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(4, 6, 4, 10); c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST;
        JScrollPane detailsScroll = new JScrollPane(detailsField); detailsScroll.setPreferredSize(new Dimension(320, 68));
        addRow(grid, c, 0, "Scholarship Title:", withError(titleField, titleError));
        addRow(grid, c, 1, "Category:", categoryField);
        addRow(grid, c, 2, "Eligible Program:", withError(programField, programError));
        addRow(grid, c, 3, "Scholarship Details:", withError(detailsScroll, detailsError));
        addRow(grid, c, 4, "Poster (PDF / PNG / JPG):", withError(buildPosterInput(), posterError));
        addRow(grid, c, 5, "Application Opens:", dateAndTime(opensDate, opensTime));
        addRow(grid, c, 6, "Application Deadline:", withError(dateAndTime(deadlineDate, deadlineTime), deadlineError));
        card.add(grid, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); buttons.setOpaque(false);
        buttons.add(clearButton); buttons.add(postButton); card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPosterInput() {
        JPanel row = new JPanel(new BorderLayout(7, 0)); row.setOpaque(false);
        JButton browse = createActionButton("Browse Poster");
        browse.setPreferredSize(new Dimension(140, 36)); browse.addActionListener(event -> choosePoster());
        row.add(posterField, BorderLayout.CENTER); row.add(browse, BorderLayout.EAST); return row;
    }

    private JPanel buildAdvertisementList() {
        JPanel card = createCard("Scholarship Advertisements");
        JPanel bar = new JPanel(new BorderLayout()); bar.setOpaque(false); bar.add(editButton, BorderLayout.EAST);
        card.add(bar, BorderLayout.NORTH); card.add(new JScrollPane(advertisementTable), BorderLayout.CENTER); return card;
    }

    private JPanel dateAndTime(CalendarDatePicker date, JSpinner time) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)); row.setOpaque(false);
        date.setPreferredSize(new Dimension(190, 32)); time.setPreferredSize(new Dimension(125, 32));
        row.add(date); row.add(createLabel("Time")); row.add(time); return row;
    }

    private JPanel withError(Component field, JLabel error) {
        JPanel panel = new JPanel(new BorderLayout(0, 2)); panel.setOpaque(false); panel.add(field, BorderLayout.CENTER); panel.add(error, BorderLayout.SOUTH); return panel;
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row, String label, Component input) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; panel.add(createLabel(label), c);
        c.gridx = 1; c.weightx = 1; panel.add(input, c);
    }

    private JLabel errorLabel() { JLabel label = new JLabel(" "); label.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.PLAIN, 11)); label.setForeground(Theme.ERROR); return label; }

    private JSpinner createTimePicker(LocalTime time) {
        Date value = Date.from(time.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toInstant());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(value, null, null, java.util.Calendar.MINUTE));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "hh:mm a")); return spinner;
    }

    /** Opens a file chooser; the Controller later checks the selected file. */
    private void choosePoster() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Poster files (PDF, PNG, JPG, JPEG)", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            posterField.setText(chooser.getSelectedFile().getAbsolutePath());
            showFieldError("poster", "");
        }
    }

    private void configureTable() {
        advertisementTable.setRowHeight(34); advertisementTable.setFillsViewportHeight(true); advertisementTable.setAutoCreateRowSorter(true);
        JTableHeader header = advertisementTable.getTableHeader(); header.setOpaque(true); header.setBackground(Theme.SIDEBAR); header.setForeground(Color.WHITE); header.setFont(Theme.BUTTON_FONT);
        advertisementTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected) { setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252)); setForeground(column == 4 ? Theme.ACCENT : Theme.TEXT_MAIN); }
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7)); return cell;
            }
        });
    }

    public String getTitleValue() { return titleField.getText().trim(); }
    public String getCategoryValue() { return String.valueOf(categoryField.getSelectedItem()); }
    public String getProgramValue() { return String.valueOf(programField.getSelectedItem()); }
    public String getDetailsValue() { return detailsField.getText().trim(); }
    public String getPosterPathValue() { return posterField.getText().trim(); }
    public LocalDateTime getOpensValue() { return toDateTime(opensDate, opensTime); }
    public LocalDateTime getDeadlineValue() { return toDateTime(deadlineDate, deadlineTime); }
    public String getEditingId() { return editingId; }

    private LocalDateTime toDateTime(CalendarDatePicker date, JSpinner timeSpinner) {
        Date value = (Date) timeSpinner.getValue();
        LocalTime time = value.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        return LocalDateTime.of(date.getDate(), time);
    }

    /** Shows a validation message directly below the field that needs attention. */
    public void showFieldError(String field, String message) {
        JLabel target = "title".equals(field) ? titleError : "program".equals(field) ? programError : "details".equals(field) ? detailsError : "poster".equals(field) ? posterError : deadlineError;
        target.setText(message == null || message.isEmpty() ? " " : message);
        target.setForeground(Theme.ERROR);
        /**border on input field of title */
        if ("title".equals(field)) titleField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("program".equals(field)) programField.setBorder(message == null || message.isEmpty() ? javax.swing.UIManager.getBorder("ComboBox.border") : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("details".equals(field)) detailsField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("poster".equals(field)) posterField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
    }

    public void clearMessages() {
        showFieldError("title", ""); showFieldError("program", ""); showFieldError("details", ""); showFieldError("poster", ""); showFieldError("deadline", "");
        statusMessage.setText(" "); statusMessage.setForeground(Theme.TEXT_MUTED);
    }

    public void showStatus(String message, boolean success) {
        statusMessage.setText(message == null || message.isEmpty() ? " " : message);
        statusMessage.setForeground(success ? Theme.SUCCESS : Theme.ERROR);
    }

    public void setAdvertisements(List<ScholarshipAdvertisementDomain> records) {
        tableModel.setRecords(records);
    }

    public ScholarshipAdvertisementDomain getSelectedAdvertisement() {
        int selectedRow = advertisementTable.getSelectedRow();
        if (selectedRow < 0) return null;
        return tableModel.getRecord(advertisementTable.convertRowIndexToModel(selectedRow));
    }

    /** Copies a selected advertisement's saved values into the edit form. */
    public void loadAdvertisementForEdit(ScholarshipAdvertisementDomain ad) {
        editingId = ad.getAdvertisementId(); titleField.setText(ad.getTitle()); categoryField.setSelectedItem(ad.getCategory());
        programField.setSelectedItem(ad.getEligibleProgram()); detailsField.setText(ad.getDetails()); posterField.setText(ad.getPosterPath());
        opensDate.setDate(ad.getApplicationOpens().toLocalDate()); deadlineDate.setDate(ad.getApplicationDeadline().toLocalDate());
        opensTime.setValue(createTimePicker(ad.getApplicationOpens().toLocalTime()).getValue());
        deadlineTime.setValue(createTimePicker(ad.getApplicationDeadline().toLocalTime()).getValue());
        postButton.setText("Save Changes"); clearMessages();
    }

    /** Restores the default values and returns the form to create mode. */
    public void clearForm() {
        editingId = ""; titleField.setText(""); categoryField.setSelectedIndex(0); programField.setSelectedIndex(0); detailsField.setText(""); posterField.setText("");
        opensDate.setDate(LocalDate.now().plusDays(1)); deadlineDate.setDate(LocalDate.now().plusDays(30));
        opensTime.setValue(createTimePicker(LocalTime.of(9, 0)).getValue()); deadlineTime.setValue(createTimePicker(LocalTime.of(17, 0)).getValue());
        postButton.setText("Post Advertisement"); clearMessages();
    }

    /** Supplies rows and labels for the advertisement JTable. */
    private final class AdvertisementTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "SCHOLARSHIP", "CATEGORY", "PROGRAM", "STATUS", "APPLICATION PERIOD", "POSTER"};
        private List<ScholarshipAdvertisementDomain> records = new ArrayList<>();
        void setRecords(List<ScholarshipAdvertisementDomain> values) { records = new ArrayList<>(values); fireTableDataChanged(); }
        ScholarshipAdvertisementDomain getRecord(int row) { return records.get(row); }
        public int getRowCount() { return records.size(); }
        public int getColumnCount() { return columns.length; }
        public String getColumnName(int column) { return columns[column]; }
        public Object getValueAt(int row, int column) {
            ScholarshipAdvertisementDomain ad = records.get(row);
            switch (column) {
                case 0: return ad.getAdvertisementId();
                case 1: return ad.getTitle();
                case 2: return ad.getCategory();
                case 3: return ad.getEligibleProgram();
                case 4: return ad.isActive() ? "Advertised" : "Deadline Passed";
                case 5: return ad.getApplicationOpens().toString().replace('T', ' ') + " – " + ad.getApplicationDeadline().toString().replace('T', ' ');
                default: return new File(ad.getPosterPath()).getName();
            }
        }
    }
}
