package view.student;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import controller.student.EligibilityController;
import model.repository.UserStore;
import view.shared.BackButton;
import view.shared.FormFeedback;
import view.shared.Sidebar;
import view.shared.SmsScreenTemplate;
import view.shared.Theme;

/** Shows the information form for the eligibility screen. */
public class CheckEligibility extends SmsScreenTemplate {
    private final EligibilityController controller = new EligibilityController();
    private final FormFeedback feedback = new FormFeedback();
    private final JLabel message = new JLabel("Enter your information and check it.");

    private final JComboBox<String> studentIdBox = createStudentIdBox();
    private final JTextField emailField = new JTextField();
    private final JSpinner cgpaSpinner = new JSpinner(new SpinnerNumberModel(0.00, 0.00, 4.00, 0.01));
    private final JTextField incomeField = new JTextField();
    private final JTextField billsField = new JTextField();
    private final JComboBox<String> siblingsBox = new JComboBox<>(
        new String[] { "Choose one", "0", "1", "2", "3", "4 or more" }
    );
    private final JCheckBox orphanBox = new JCheckBox("I am an orphan");

    private JPanel marksheetPicker;
    private JPanel feeSlipPicker;
    private File marksheetFile;
    private File feeSlipFile;

    public CheckEligibility() {
        super("Check Eligibility");
        add(BackButton.header("Check Eligibility Criteria", () -> controller.goBack(this)),
            BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        Sidebar.install(this);
        setVisible(true);
    }

    private static JComboBox<String> createStudentIdBox() {
        JComboBox<String> box = new JComboBox<>();
        box.addItem("Choose Student ID");
        for (String studentId : UserStore.STUDENT_IDS) {
            box.addItem(studentId);
        }
        return box;
    }

    private JPanel buildForm() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel form = Theme.card();
        form.setLayout(new GridBagLayout());
        form.setPreferredSize(new Dimension(620, 500));

        addRow(form, 0, "Student ID", studentIdBox);
        addRow(form, 1, "Email", emailField);
        JSpinner.NumberEditor cgpaEditor = new JSpinner.NumberEditor(cgpaSpinner, "0.00");
        cgpaSpinner.setEditor(cgpaEditor);
        Theme.styleText(cgpaEditor.getTextField());
        cgpaEditor.getTextField().setEditable(false);
        cgpaSpinner.setPreferredSize(Theme.INPUT_SIZE);
        addRow(form, 2, "CGPA (0.00 to 4.00)", cgpaSpinner);
        addRow(form, 3, "Monthly family income", incomeField);
        addRow(form, 4, "Monthly bills", billsField);
        addRow(form, 5, "Number of siblings", siblingsBox);
        marksheetPicker = createDocumentPicker(true);
        addRow(form, 6, "Marksheet (DOCX)", marksheetPicker);
        feeSlipPicker = createDocumentPicker(false);
        addRow(form, 7, "Sibling fee slip (DOCX)", feeSlipPicker);

        orphanBox.setBackground(Color.WHITE);
        orphanBox.setFont(Theme.INPUT_FONT);
        GridBagConstraints check = new GridBagConstraints();
        check.gridx = 1;
        check.gridy = 8;
        check.anchor = GridBagConstraints.WEST;
        check.insets = new Insets(8, 8, 8, 8);
        form.add(orphanBox, check);

        page.add(form);
        return page;
    }

    private JPanel createDocumentPicker(boolean isMarksheet) {
        JPanel picker = new JPanel(new BorderLayout(8, 0));
        picker.setOpaque(false);

        JLabel fileName = Theme.label("No file selected");
        JButton chooseButton = new JButton("Choose DOCX");
        Theme.styleButton(chooseButton);
        chooseButton.addActionListener(event -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle(isMarksheet ? "Choose Marksheet" : "Choose Sibling Fee Slip");
            chooser.setAcceptAllFileFilterUsed(false);
            chooser.setFileFilter(
                new FileNameExtensionFilter("Word document (*.docx)", "docx")
            );

            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selectedFile = chooser.getSelectedFile();
                if (!selectedFile.getName().toLowerCase().endsWith(".docx")) {
                    message.setText("Choose a DOCX file.");
                    return;
                }

                fileName.setText(selectedFile.getName());
                if (isMarksheet) {
                    marksheetFile = selectedFile;
                } else {
                    feeSlipFile = selectedFile;
                }
            }
        });

        picker.add(chooseButton, BorderLayout.WEST);
        picker.add(fileName, BorderLayout.CENTER);
        return picker;
    }

    private void addRow(JPanel form, int row, String labelText, Component input) {
        GridBagConstraints labelPosition = new GridBagConstraints();
        labelPosition.gridx = 0;
        labelPosition.gridy = row;
        labelPosition.anchor = GridBagConstraints.WEST;
        labelPosition.insets = new Insets(8, 8, 8, 14);
        form.add(Theme.label(labelText), labelPosition);

        if (input instanceof JTextField) {
            Theme.styleText((JTextField) input);
        } else if (input instanceof JComboBox<?>) {
            Theme.styleCombo((JComboBox<?>) input);
        }

        GridBagConstraints inputPosition = new GridBagConstraints();
        inputPosition.gridx = 1;
        inputPosition.gridy = row;
        inputPosition.fill = GridBagConstraints.HORIZONTAL;
        inputPosition.weightx = 1;
        inputPosition.insets = new Insets(8, 8, 8, 8);
        form.add(input, inputPosition);
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setBackground(Theme.PAGE_BG);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 28, 18, 28));

        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        footer.add(message, BorderLayout.CENTER);

        JButton checkButton = new JButton("Check Eligibility");
        Theme.styleButton(checkButton);
        checkButton.addActionListener(event -> checkForm());
        footer.add(checkButton, BorderLayout.EAST);
        return footer;
    }

    private void checkForm() {
        feedback.clearHighlights();

        Object selectedId = studentIdBox.getSelectedItem();
        String studentId = selectedId == null || "Choose Student ID".equals(selectedId)
            ? "" : selectedId.toString();
        boolean orphan = orphanBox.isSelected();
        Object selectedSiblings = siblingsBox.getSelectedItem();
        boolean siblingCountMissing = selectedSiblings == null
            || "Choose one".equals(selectedSiblings);

        boolean missing = false;
        feedback.markMissing(studentIdBox, studentId.isEmpty());
        feedback.markMissing(emailField, emailField.getText().trim().isEmpty());
        feedback.markMissing(cgpaSpinner, false);
        feedback.markMissing(marksheetPicker, marksheetFile == null);

        if (!orphan) {
            feedback.markMissing(incomeField, incomeField.getText().trim().isEmpty());
            feedback.markMissing(billsField, billsField.getText().trim().isEmpty());
            feedback.markMissing(siblingsBox, siblingCountMissing);

            boolean needsFeeSlip = !siblingCountMissing && !"0".equals(selectedSiblings);
            feedback.markMissing(feeSlipPicker, needsFeeSlip && feeSlipFile == null);
        }

        String result = controller.checkEligibility(
            studentId,
            emailField.getText(),
            cgpaSpinner.getValue().toString(),
            incomeField.getText(),
            billsField.getText(),
            (String) siblingsBox.getSelectedItem(),
            marksheetFile == null ? "" : marksheetFile.getAbsolutePath(),
            feeSlipFile == null ? "" : feeSlipFile.getAbsolutePath(),
            orphan
        );

        if (result.startsWith("Eligible") || result.startsWith("Not eligible under")) {
            message.setForeground(Theme.TEXT_MUTED);
            message.setText(result);
        } else {
            showError(result);
        }
    }

    private void showError(String text) {
        message.setForeground(FormFeedback.ERROR_COLOR);
        message.setText(text);
    }


}

