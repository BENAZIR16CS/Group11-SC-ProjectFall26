package view.committee;

import controller.committee.VerifyApplicationsController;
import view.shared.committee.SmsBaseScreenTemplate;
import view.shared.committee.Theme;
import view.shared.PlaceholderTextArea;
import model.domain.committee.ApplicationDomain;
import model.domain.committee.SupportingDocumentDomain;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** View: shows applications and documents, then sends review actions to the Controller. */
public final class VerifyApplicationsView extends SmsBaseScreenTemplate {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private final VerifyApplicationsController controller;
    private final List<ApplicationDomain> applications;
    private final ApplicationTableModel tableModel;
    private final JTable applicationTable;
    private final List<JComboBox<String>> documentChoices = new ArrayList<>();
    private final JPanel documentRows = new JPanel(new GridBagLayout());
    private final JLabel selectedDetails = new JLabel("Select a pending application from the list.");
    private final JLabel inlineMessage = new JLabel(" ");
    private final JTextArea reviewerNotes = new PlaceholderTextArea(3, 24, "Explain what the student needs to correct or clarify.");
    private final JButton verifyButton = createActionButton("Verify Application");
    private final JButton returnButton = new JButton("Return for Correction");
    private ApplicationDomain selectedApplication;

    /** Builds the screen and connects user actions to the verification Controller. */
    public VerifyApplicationsView(VerifyApplicationsController controller) {
        super("Verify Applications", "Verify Applications");
        this.controller = controller;
        this.applications = controller.getApplications();
        this.tableModel = new ApplicationTableModel();
        this.applicationTable = new JTable(tableModel);
        buildScreen();
        applicationTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showSelectedApplication();
        });
        verifyButton.addActionListener(event -> verifySelectedApplication());
        returnButton.addActionListener(event -> returnSelectedApplication());
        setReviewEnabled(false);
        if (!controller.getDatabaseError().isEmpty()) showInlineMessage(controller.getDatabaseError(), true);
    }

    /** Lays out the page using the common navbar, sidebar, and page spacing. */
    private void buildScreen() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        contentPanel.add(page, BorderLayout.CENTER);

        JLabel title = new JLabel("Verify Student Applications");
        title.setFont(Theme.TITLE_FONT); title.setForeground(Theme.SIDEBAR);
        JLabel subtitle = new JLabel("Review submitted documents before marking an application verified.");
        subtitle.setForeground(Theme.TEXT_MUTED);
        JPanel heading = new JPanel(new BorderLayout(0, 5)); heading.setOpaque(false);
        heading.add(title, BorderLayout.NORTH); heading.add(subtitle, BorderLayout.SOUTH);
        page.add(heading, BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(0, 12)); main.setOpaque(false);
        main.add(buildApplicationList(), BorderLayout.CENTER);
        main.add(buildDocumentReview(), BorderLayout.SOUTH);
        page.add(main, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(10, 0)); footer.setOpaque(false);
        inlineMessage.setFont(Theme.INPUT_FONT); inlineMessage.setForeground(Theme.TEXT_MUTED);
        footer.add(inlineMessage, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); buttons.setOpaque(false);
        returnButton.setFont(Theme.BUTTON_FONT); returnButton.setForeground(Color.WHITE); returnButton.setBackground(Theme.ACCENT);
        returnButton.setFocusPainted(false); returnButton.setPreferredSize(Theme.BUTTON_SIZE);
        buttons.add(returnButton); buttons.add(verifyButton); footer.add(buttons, BorderLayout.EAST);
        page.add(footer, BorderLayout.SOUTH);
    }

    /** Displays submitted applications and lets the committee member choose one. */
    private JPanel buildApplicationList() {
        applicationTable.setRowHeight(32);
        applicationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        applicationTable.setFillsViewportHeight(true);
        applicationTable.setAutoCreateRowSorter(true);
        JTableHeader header = applicationTable.getTableHeader();
        header.setOpaque(true); header.setBackground(Theme.SIDEBAR); header.setForeground(Color.WHITE); header.setFont(Theme.BUTTON_FONT);
        applicationTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (!selected) {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    setForeground(column == 4 ? Theme.ACCENT : Theme.TEXT_MAIN);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                return cell;
            }
        });
        JScrollPane scroll = new JScrollPane(applicationTable);
        scroll.setPreferredSize(new Dimension(800, 205));
        return createCard("Submitted Applications", scroll);
    }

    /** Displays student details, document filenames, review choices, and notes. */
    private JPanel buildDocumentReview() {
        JPanel card = createCard("Selected Application and Document Review");
        JPanel content = new JPanel(new BorderLayout(0, 8)); content.setOpaque(false);
        selectedDetails.setFont(Theme.LABEL_FONT); selectedDetails.setForeground(Theme.TEXT_MAIN);
        content.add(selectedDetails, BorderLayout.NORTH);

        documentRows.setOpaque(false);
        content.add(documentRows, BorderLayout.CENTER);

        reviewerNotes.setFont(Theme.INPUT_FONT); reviewerNotes.setLineWrap(true); reviewerNotes.setWrapStyleWord(true);
        JScrollPane noteScroll = new JScrollPane(reviewerNotes); noteScroll.setPreferredSize(new Dimension(300, 56));
        JPanel notesPanel = new JPanel(new BorderLayout(0, 3)); notesPanel.setOpaque(false);
        notesPanel.add(new JLabel("Message to student (required when returning for correction)"), BorderLayout.NORTH);
        notesPanel.add(noteScroll, BorderLayout.CENTER); content.add(notesPanel, BorderLayout.SOUTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    /** Loads the selected row's values into the document review section. */
    private void showSelectedApplication() {
        int viewRow = applicationTable.getSelectedRow();
        if (viewRow < 0) {
            selectedApplication = null; setReviewEnabled(false);
            selectedDetails.setText("Select a submitted application from the list.");
            renderDocumentRows();
            return;
        }
        int modelRow = applicationTable.convertRowIndexToModel(viewRow);
        selectedApplication = applications.get(modelRow);
        selectedDetails.setText(selectedApplication.getStudent().getFullName() + "   |   "
            + selectedApplication.getStudent().getRegistrationNumber() + "   |   "
            + selectedApplication.getStudent().getProgram() + "   |   " + selectedApplication.getScholarshipName());
        renderDocumentRows();
        reviewerNotes.setText(selectedApplication.getFeedbackReason());
        boolean waitingForReview = "Submitted".equals(selectedApplication.getStatus())
                || "Needs Correction".equals(selectedApplication.getStatus());
        setReviewEnabled(waitingForReview);
        showInlineMessage(waitingForReview ? "Check each document and record its review status."
                : "This application is not waiting for review: " + selectedApplication.getStatus(), false);
    }

    /** Builds one review control for every document saved with the selected application. */
    private void renderDocumentRows() {
        documentRows.removeAll();
        documentChoices.clear();

        if (selectedApplication == null || selectedApplication.getDocuments().isEmpty()) {
            JLabel empty = new JLabel(selectedApplication == null
                    ? "Select an application to see its uploaded documents."
                    : "No documents were saved with this application.");
            empty.setForeground(Theme.TEXT_MUTED);
            documentRows.add(empty, new GridBagConstraints());
        } else {
            for (int i = 0; i < selectedApplication.getDocuments().size(); i++) {
                SupportingDocumentDomain document = selectedApplication.getDocuments().get(i);
                GridBagConstraints constraints = new GridBagConstraints();
                constraints.gridy = i;
                constraints.insets = new Insets(4, 6, 4, 8);
                constraints.fill = GridBagConstraints.HORIZONTAL;
                constraints.anchor = GridBagConstraints.WEST;

                JLabel type = new JLabel(document.getDocumentType());
                type.setFont(Theme.BUTTON_FONT);
                constraints.gridx = 0;
                constraints.weightx = 0;
                documentRows.add(type, constraints);

                JLabel fileName = new JLabel(document.getFileName());
                fileName.setText(displayFileName(document.getFileName()));
                fileName.setForeground(Theme.ACCENT);
                fileName.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                fileName.setToolTipText("Click to open " + fileName.getText());
                fileName.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                        openDocument(document);
                    }
                });
                constraints.gridx = 1;
                constraints.weightx = 1;
                documentRows.add(fileName, constraints);

                JComboBox<String> status = new JComboBox<>(
                        new String[]{"Not Reviewed", "Verified", "Needs Correction"});
                Theme.styleCombo(status);
                status.setSelectedItem(document.getReviewStatus());
                documentChoices.add(status);
                constraints.gridx = 2;
                constraints.weightx = 0;
                documentRows.add(status, constraints);
            }
        }
        documentRows.revalidate();
        documentRows.repaint();
    }

    /** Opens the chosen document with the computer's default PDF or Word application. */
    private void openDocument(SupportingDocumentDomain document) {
        File file = findDocumentFile(document.getFileName());
        if (file == null) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Locate " + displayFileName(document.getFileName()));
            chooser.setAcceptAllFileFilterUsed(false);
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "PDF or Word document", "pdf", "docx"));
            chooser.setSelectedFile(new File(displayFileName(document.getFileName())));
            int choice = chooser.showOpenDialog(this);
            if (choice != JFileChooser.APPROVE_OPTION) return;

            file = chooser.getSelectedFile();
            String saveError = controller.updateDocumentPath(
                    selectedApplication, document, file.getAbsolutePath());
            if (saveError != null) {
                showInlineMessage("Could not save the file location: " + saveError, true);
            }
        }

        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                showInlineMessage("This computer does not support opening files from the app.", true);
                return;
            }
            Desktop.getDesktop().open(file);
            showInlineMessage("Opened " + file.getName() + " with its default application.", false);
        } catch (Exception error) {
            showInlineMessage("Could not open " + file.getName() + ": " + error.getMessage(), true);
        }
    }

    /** Finds an absolute saved path, or checks common folders for legacy name-only paths. */
    private File findDocumentFile(String storedPath) {
        File saved = new File(storedPath == null ? "" : storedPath.trim());
        if (saved.isFile()) return saved;

        String name = saved.getName();
        String userHome = System.getProperty("user.home", "");
        File[] commonLocations = {
            new File(System.getProperty("user.dir", "."), name),
            new File(new File(userHome, "Downloads"), name),
            new File(new File(userHome, "Documents"), name),
            new File(new File(userHome, "Desktop"), name)
        };
        for (File location : commonLocations) {
            if (location.isFile()) return location;
        }
        return null;
    }

    private String displayFileName(String storedPath) {
        return new File(storedPath == null ? "" : storedPath.trim()).getName();
    }

    /** Checks first, then asks for confirmation only at the final Verify action. */
    private void verifySelectedApplication() {
        if (selectedApplication == null) { showInlineMessage("Select an application first.", true); return; }
        List<String> statuses = getSelectedDocumentStatuses();
        String error = controller.checkBeforeVerifying(selectedApplication, statuses);
        if (error != null) { showInlineMessage(error, true); return; }

        // This is the only confirmation popup in this screen: it appears at final verification.
        int answer = javax.swing.JOptionPane.showConfirmDialog(this,
            "Verify the documents and save this application decision?", "Confirm Verification",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != javax.swing.JOptionPane.YES_OPTION) return;
        String result = controller.verify(selectedApplication, statuses, reviewerNotes.getText());
        if (result != null) { showInlineMessage(result, true); return; }
        finishReview("Application verified and saved.");
    }

    /** Returns a reviewed application with corrections without opening a popup. */
    private void returnSelectedApplication() {
        if (selectedApplication == null) { showInlineMessage("Select an application first.", true); return; }
        String error = controller.returnForCorrection(selectedApplication, getSelectedDocumentStatuses(), reviewerNotes.getText());
        if (error != null) { showInlineMessage(error, true); return; }
        finishReview("Application returned for correction.");
    }

    private List<String> getSelectedDocumentStatuses() {
        List<String> statuses = new ArrayList<>();
        for (JComboBox<String> choice : documentChoices) statuses.add(String.valueOf(choice.getSelectedItem()));
        return statuses;
    }

    private void finishReview(String message) {
        tableModel.fireTableDataChanged();
        setReviewEnabled(false);
        showInlineMessage(message, false);
    }

    /** Enables review controls only while an application is awaiting document review. */
    private void setReviewEnabled(boolean enabled) {
        for (JComboBox<String> choice : documentChoices) choice.setEnabled(enabled);
        reviewerNotes.setEnabled(enabled); verifyButton.setEnabled(enabled); returnButton.setEnabled(enabled);
    }

    private void showInlineMessage(String message, boolean error) {
        inlineMessage.setText(message == null || message.isEmpty() ? " " : message);
        inlineMessage.setForeground(error ? Theme.ERROR : Theme.SUCCESS);
    }

    /** Supplies application values and headings for the application table. */
    private final class ApplicationTableModel extends AbstractTableModel {
        private final String[] columns = {"APPLICATION NUMBER", "STUDENT", "SCHOLARSHIP", "PROGRAM", "SUBMITTED", "STATUS"};
        public int getRowCount() { return applications.size(); }
        public int getColumnCount() { return columns.length; }
        public String getColumnName(int column) { return columns[column]; }
        public Object getValueAt(int row, int column) {
            ApplicationDomain application = applications.get(row);
            switch (column) {
                case 0: return application.getApplicationNumber();
                case 1: return application.getStudent().getFullName();
                case 2: return application.getScholarshipName();
                case 3: return application.getStudent().getProgram();
                case 4: return application.getSubmittedOn().format(DATE_FORMAT);
                default: return application.getStatus();
            }
        }
    }
}
