import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * SMS base screen template.
 * Screens extend this class so they share SMS window setup and UI helpers.
 */
public abstract class SmsBaseScreenTemplate extends JFrame {

    // New screens can put their controls inside this shared page area.
    protected final JPanel contentPanel = new JPanel(new GridBagLayout());

    // All screens use the existing SMS colors, sizes, and fonts from Theme.java.
    protected SmsBaseScreenTemplate(String screenName) {
        Theme.setupFrame(this, "SMS - " + screenName);
        contentPanel.setBackground(Theme.PAGE_BG);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));

        // Each screen arranges its own content, while sharing this setup and helpers.
    }

    // A reusable white box for a form or group of information.
    protected JPanel createCard(String headingText) {
        JPanel card = Theme.card();
        card.setLayout(new java.awt.BorderLayout(0, 16));

        JLabel heading = new JLabel(headingText, SwingConstants.CENTER);
        heading.setFont(Theme.TITLE_FONT);
        heading.setForeground(Theme.TEXT_MAIN);
        card.add(heading, BorderLayout.NORTH);
        card.setPreferredSize(new Dimension(520, 420));
        return card;
    }

    // Reusable label and input controls.
    protected JLabel createLabel(String text) {
        return Theme.label(text);
    }

    protected JTextField createTextField() {
        JTextField field = new JTextField();
        Theme.styleText(field);
        return field;
    }

    protected JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        Theme.styleText(field);
        return field;
    }

    protected JComboBox<String> createDropDown(String... choices) {
        JComboBox<String> box = new JComboBox<>(choices);
        Theme.styleCombo(box);
        return box;
    }

    // Reusable blue action button and simple error/success messages.
    protected JButton createActionButton(String text) {
        JButton button = new JButton(text);
        Theme.styleButton(button);
        return button;
    }

    protected void showTemplateError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check", JOptionPane.ERROR_MESSAGE);
    }

    protected void showTemplateSuccess(String message) {
        JOptionPane.showMessageDialog(this, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    // Hide this screen while a child screen is open; show it again when the child closes.
    protected void openChild(JFrame child) {
        setVisible(false);
        child.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                setVisible(true);
            }
        });
    }
}
