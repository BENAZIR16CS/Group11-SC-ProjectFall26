import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Small example showing how to start a new screen from SmsBaseScreenTemplate. */
public class SmsScreenTemplateExample extends SmsBaseScreenTemplate {
    private final SmsExampleController controller = new SmsExampleController();

    public SmsScreenTemplateExample() {
        super("Example Screen"); // Sets the common SMS window style.
        add(Theme.header("Example Screen"), java.awt.BorderLayout.NORTH);
        add(contentPanel, java.awt.BorderLayout.CENTER);

        JPanel card = createCard("Example Form");
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD_BG);

        JTextField nameField = createTextField();
        JButton saveButton = createActionButton("Save");
        saveButton.addActionListener(event -> {
            // UI gathers the value and sends it to the controller for checking.
            SmsExampleDomain formData = new SmsExampleDomain(nameField.getText());
            String error = controller.checkName(formData);
            if (error != null) {
                showTemplateError(error);
            } else {
                showTemplateSuccess("The name passed validation.");
            }
        });

        form.add(createLabel("Name"), position(0, 0));
        form.add(nameField, position(1, 0));
        form.add(saveButton, position(1, 1));
        card.add(form);
        contentPanel.add(card);
        setVisible(true);
    }

    private GridBagConstraints position(int column, int row) {
        GridBagConstraints position = new GridBagConstraints();
        position.gridx = column;
        position.gridy = row;
        position.insets = new Insets(8, 8, 8, 8);
        position.fill = GridBagConstraints.HORIZONTAL;
        return position;
    }
}
