package view.committee;

import controller.committee.AdvertiseScholarshipController;
import view.shared.committee.CalendarDatePicker;
import view.shared.committee.SmsBaseScreenTemplate;
import view.shared.committee.Theme;
import model.domain.committee.ScholarshipAdvertisementDomain;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import view.shared.PlaceholderTextArea;
import view.shared.PlaceholderTextField;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JOptionPane;
import javax.swing.SpinnerDateModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** View: builds the Advertise Scholarship UI and displays Controller results. */
public final class AdvertiseScholarshipView extends SmsBaseScreenTemplate {
    private final JTextField titleField = new PlaceholderTextField("e.g., Fall 2027 Merit Scholarship");
    private final JComboBox<String> categoryField = createDropDown("Select category...");
    private final JComboBox<String> programField = createDropDown("Select program...");
    private final JTextArea detailsField = new PlaceholderTextArea(3, 24, "Describe the scholarship, eligibility requirements, and supporting details.");
    private final JTextField posterField = new PlaceholderTextField("Choose a PDF, JPG, or PNG poster");
    private final CalendarDatePicker opensDate = new CalendarDatePicker(LocalDate.now().plusDays(1));
    private final CalendarDatePicker deadlineDate = new CalendarDatePicker(LocalDate.now().plusDays(30));
    private final JSpinner opensTime = createTimePicker(LocalTime.of(9, 0));
    private final JSpinner deadlineTime = createTimePicker(LocalTime.of(17, 0));
    private final JLabel titleError = errorLabel(), categoryError = errorLabel(), programError = errorLabel(), detailsError = errorLabel();
    private final JLabel posterError = errorLabel(), deadlineError = errorLabel(), statusMessage = new JLabel(" ");
    private final JButton postButton = createActionButton("Post Advertisement");
    private final JButton clearButton = new JButton("Clear Form"), editButton = new JButton("Edit Selected");
    private final JButton viewPosterButton = new JButton("View Poster");
    private final JButton removeButton = new JButton("Delete Selected");
    private final AdvertisementTableModel tableModel = new AdvertisementTableModel();
    private final JTable advertisementTable = new JTable(tableModel);
    private AdvertiseScholarshipController controller;
    private String editingId = "";

    /** Creates the UI and delegates button work to the Controller. */
    public AdvertiseScholarshipView() {
        super("Advertise Scholarship", "Advertise Scholarships");
        contentPanel.add(buildPage(), BorderLayout.CENTER);
        postButton.setEnabled(false);
        Theme.styleText(titleField);
        Theme.styleText(posterField);
        posterField.setEditable(false);
        detailsField.setFont(Theme.INPUT_FONT); detailsField.setLineWrap(true); detailsField.setWrapStyleWord(true);
        detailsField.setBorder(Theme.inputBorder());
        detailsField.setToolTipText("Include the eligibility requirements and any instructions for applicants.");
        posterField.setToolTipText("Choose a readable poster file (maximum 5 MB).");
        postButton.addActionListener(event -> { if (controller != null) controller.saveFromView(); });
        clearButton.addActionListener(event -> { if (controller != null) controller.clearForm(); });
        editButton.addActionListener(event -> { if (controller != null) controller.loadSelectedForEdit(); });
        Theme.styleButton(viewPosterButton);
        viewPosterButton.addActionListener(event -> viewSelectedPoster());
        Theme.styleButton(editButton);
        styleManagementSecondaryButton(editButton);
        styleManagementSecondaryButton(removeButton);
        configureManagementButton(viewPosterButton);
        configureManagementButton(editButton);
        configureManagementButton(removeButton);
        viewPosterButton.setEnabled(false);
        editButton.setEnabled(false);
        removeButton.setEnabled(false);
        removeButton.addActionListener(event -> { if (controller != null) controller.removeSelectedAdvertisement(); });
        configureTable();
        advertisementTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) updateManagementButtons();
        });
        advertisementTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                int row = advertisementTable.rowAtPoint(event.getPoint());
                int column = advertisementTable.columnAtPoint(event.getPoint());
                if (row >= 0 && column >= 0
                        && advertisementTable.convertColumnIndexToModel(column) == 6) {
                    advertisementTable.setRowSelectionInterval(row, row);
                    viewSelectedPoster();
                }
            }
        });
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
        addRow(grid, c, 1, "Category:", withError(categoryField, categoryError));
        addRow(grid, c, 2, "Eligible Program:", withError(programField, programError));
        addRow(grid, c, 3, "Scholarship Details:", withError(detailsScroll, detailsError));
        addRow(grid, c, 4, "Poster (PDF / JPG / PNG, max 5 MB):", withError(buildPosterInput(), posterError));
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
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 12));
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("Scholarship Advertisements");
        heading.setFont(Theme.HEADING_FONT);
        heading.setForeground(Theme.SIDEBAR);
        JLabel description = new JLabel("Select an advertisement to edit, remove, or view its poster.");
        description.setFont(Theme.INPUT_FONT);
        description.setForeground(Theme.TEXT_MUTED);
        titleBlock.add(heading);
        titleBlock.add(javax.swing.Box.createVerticalStrut(3));
        titleBlock.add(description);
        card.add(titleBlock, BorderLayout.NORTH);
        card.add(new JScrollPane(advertisementTable), BorderLayout.CENTER);

        JPanel actionRow = new JPanel(new BorderLayout(12, 0));
        actionRow.setOpaque(false);
        JLabel selectionHint = new JLabel("Select an advertisement to view its poster, edit it, or delete it.");
        selectionHint.setFont(Theme.INPUT_FONT);
        selectionHint.setForeground(Theme.TEXT_MUTED);
        actionRow.add(selectionHint, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(viewPosterButton);
        buttons.add(editButton);
        buttons.add(removeButton);
        actionRow.add(buttons, BorderLayout.EAST);
        card.add(actionRow, BorderLayout.SOUTH);
        return card;
    }

    private void configureManagementButton(JButton button) {
        int width = button == viewPosterButton ? 150 : button == editButton ? 124 : 136;
        int height = 36;
        button.setPreferredSize(new Dimension(width, height));
        button.setMinimumSize(new Dimension(width, height));
        button.setFont(Theme.BUTTON_FONT);
        button.setFocusPainted(false);
    }

    private void styleManagementSecondaryButton(JButton button) {
        button.setFont(Theme.BUTTON_FONT);
        button.setForeground(Theme.SIDEBAR);
        button.setBackground(Color.WHITE);
        button.setOpaque(true);
        button.setBorderPainted(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private void updateManagementButtons() {
        boolean selected = advertisementTable.getSelectedRow() >= 0;
        viewPosterButton.setEnabled(selected);
        editButton.setEnabled(selected);
        removeButton.setEnabled(selected);
    }

    /** Previews image posters in the app and opens PDF posters in the default PDF reader. */
    private void viewSelectedPoster() {
        ScholarshipAdvertisementDomain selected = getSelectedAdvertisement();
        if (selected == null) {
            showStatus("Select an advertisement to view its poster.", false);
            return;
        }

        File poster = new File(selected.getPosterPath());
        if (!poster.isFile() || !poster.canRead()) {
            showStatus("The saved poster file cannot be found on this computer: " + poster.getPath(), false);
            return;
        }

        String fileName = poster.getName().toLowerCase(java.util.Locale.ROOT);
        if (fileName.endsWith(".png") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            showImagePoster(selected, poster);
            return;
        }

        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                showStatus("This computer cannot open PDF files from the app.", false);
                return;
            }
            Desktop.getDesktop().open(poster);
            showStatus("Opened " + poster.getName() + " in the default PDF reader.", true);
        } catch (Exception error) {
            showStatus("Could not open the poster: " + error.getMessage(), false);
        }
    }

    private void showImagePoster(ScholarshipAdvertisementDomain advertisement, File poster) {
        try {
            BufferedImage image = ImageIO.read(poster);
            if (image == null) {
                showStatus("This image poster could not be displayed.", false);
                return;
            }
            double scale = Math.min(1.0, Math.min(900.0 / image.getWidth(), 650.0 / image.getHeight()));
            Image scaled = image.getScaledInstance(
                    Math.max(1, (int) (image.getWidth() * scale)),
                    Math.max(1, (int) (image.getHeight() * scale)), Image.SCALE_SMOOTH);
            JDialog preview = new JDialog(this, "Poster Preview - " + advertisement.getTitle(), true);
            preview.add(new JScrollPane(new javax.swing.JLabel(new ImageIcon(scaled))));
            preview.setSize(Math.min(960, Math.max(500, (int) (image.getWidth() * scale) + 40)),
                    Math.min(720, Math.max(400, (int) (image.getHeight() * scale) + 60)));
            preview.setLocationRelativeTo(this);
            preview.setVisible(true);
        } catch (Exception error) {
            showStatus("Could not display the poster: " + error.getMessage(), false);
        }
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
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Poster files (PDF, PNG, JPG, JPEG)", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selected = chooser.getSelectedFile();
            String lower = selected.getName().toLowerCase(java.util.Locale.ROOT);
            if ((!lower.endsWith(".pdf") && !lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg"))
                    || !selected.isFile() || !selected.canRead()) {
                showFieldError("poster", "Choose a readable PDF, JPG, or PNG poster.");
                return;
            }
            if (selected.length() > 5L * 1024 * 1024) {
                showFieldError("poster", "Poster must be 5 MB or smaller.");
                return;
            }
            posterField.setText(selected.getAbsolutePath());
            showFieldError("poster", "");
        }
    }

    private void configureTable() {
        advertisementTable.setRowHeight(34); advertisementTable.setFillsViewportHeight(true); advertisementTable.setAutoCreateRowSorter(true);
        advertisementTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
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
    public String getCategoryValue() { return selectedValue(categoryField, "Select category..."); }
    public String getProgramValue() { return selectedValue(programField, "Select program..."); }
    public String getDetailsValue() { return detailsField.getText().trim(); }
    public String getPosterPathValue() { return posterField.getText().trim(); }
    public LocalDateTime getOpensValue() { return toDateTime(opensDate, opensTime); }
    public LocalDateTime getDeadlineValue() { return toDateTime(deadlineDate, deadlineTime); }
    public String getEditingId() { return editingId; }

    public void setCatalogOptions(List<String> categories, List<String> programs) {
        setOptions(categoryField, "Select category...", categories);
        setOptions(programField, "Select program...", programs);
        postButton.setEnabled(!categories.isEmpty() && !programs.isEmpty());
    }

    private void setOptions(JComboBox<String> combo, String prompt, List<String> values) {
        combo.removeAllItems();
        combo.addItem(prompt);
        for (String value : values) combo.addItem(value);
        combo.setSelectedIndex(0);
    }

    private String selectedValue(JComboBox<String> combo, String prompt) {
        Object value = combo.getSelectedItem();
        return value == null || prompt.equals(value) ? "" : value.toString();
    }

    private LocalDateTime toDateTime(CalendarDatePicker date, JSpinner timeSpinner) {
        Date value = (Date) timeSpinner.getValue();
        LocalTime time = value.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        return LocalDateTime.of(date.getDate(), time);
    }

    /** Shows a validation message directly below the field that needs attention. */
    public void showFieldError(String field, String message) {
        JLabel target = "title".equals(field) ? titleError : "category".equals(field) ? categoryError : "program".equals(field) ? programError : "details".equals(field) ? detailsError : "poster".equals(field) ? posterError : deadlineError;
        target.setText(message == null || message.isEmpty() ? " " : message);
        target.setForeground(Theme.ERROR);
        /**border on input field of title */
        if ("title".equals(field)) titleField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("category".equals(field)) categoryField.setBorder(message == null || message.isEmpty() ? javax.swing.UIManager.getBorder("ComboBox.border") : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("program".equals(field)) programField.setBorder(message == null || message.isEmpty() ? javax.swing.UIManager.getBorder("ComboBox.border") : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("details".equals(field)) detailsField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
        if ("poster".equals(field)) posterField.setBorder(message == null || message.isEmpty() ? Theme.inputBorder() : BorderFactory.createLineBorder(Theme.ERROR, 2));
    }

    public void clearMessages() {
        showFieldError("title", ""); showFieldError("category", ""); showFieldError("program", ""); showFieldError("details", ""); showFieldError("poster", ""); showFieldError("deadline", "");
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

    public boolean confirmRemoveAdvertisement(String title) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove \"" + title + "\" from the student portal?\n"
                + "Students will no longer see or apply to it. Existing applications and their history will be kept.",
                "Remove scholarship advertisement", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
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

    /** Clears field values; while editing, it keeps the selected record in edit mode. */
    public void clearForm() {
        boolean editing = !editingId.isEmpty();
        resetFieldValues(editing);
    }

    /** Leaves edit mode after saving/removing a record and returns to a new advertisement. */
    public void resetForm() {
        editingId = "";
        resetFieldValues(false);
    }

    private void resetFieldValues(boolean editing) {
        titleField.setText(""); categoryField.setSelectedIndex(0); programField.setSelectedIndex(0); detailsField.setText(""); posterField.setText("");
        opensDate.setDate(LocalDate.now().plusDays(1)); deadlineDate.setDate(LocalDate.now().plusDays(30));
        opensTime.setValue(createTimePicker(LocalTime.of(9, 0)).getValue()); deadlineTime.setValue(createTimePicker(LocalTime.of(17, 0)).getValue());
        postButton.setText(editing ? "Save Changes" : "Post Advertisement"); clearMessages();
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
