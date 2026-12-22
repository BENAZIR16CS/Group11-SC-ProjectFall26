package view.shared.committee;

import java.awt.BorderLayout;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import controller.committee.CommitteeDashboardController;
import view.shared.Sidebar;
import view.committee.CommitteeDashboard;

/** Base class that gives each View the shared frame, header, sidebar, and helpers. */
public abstract class SmsBaseScreenTemplate extends JFrame {
    protected final JPanel contentPanel = new JPanel(new BorderLayout(0, 14));

    protected SmsBaseScreenTemplate(String screenName, String selectedMenu) {
        // Every use case gets the same frame, navbar, sidebar, and page spacing.
        Theme.setupFrame(this, screenName);
        contentPanel.setBackground(Theme.PAGE_BG);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        add(view.shared.Theme.systemHeader(() -> {
            new CommitteeDashboard();
            dispose();
        }), BorderLayout.NORTH);
        add(Sidebar.create(false, selectedMenu,
                item -> new CommitteeDashboardController().openOption(item, this)), BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);
    }

    protected JPanel createCard(String headingText) {
        // Shared card styling keeps forms and tables consistent between screens.
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 10));
        JLabel heading = new JLabel(headingText);
        heading.setFont(Theme.HEADING_FONT);
        heading.setForeground(Theme.SIDEBAR);
        card.add(heading, BorderLayout.NORTH);
        return card;
    }

    protected JPanel createCard(String headingText, Component body) {
        JPanel card = createCard(headingText);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // These helpers let each View create controls without repeating style settings.
    protected JLabel createLabel(String text) { return Theme.label(text); }
    protected JTextField createTextField() { JTextField field = new JTextField(); Theme.styleText(field); return field; }
    protected JPasswordField createPasswordField() { JPasswordField field = new JPasswordField(); Theme.styleText(field); return field; }
    protected JComboBox<String> createDropDown(String... values) { JComboBox<String> box = new JComboBox<>(values); Theme.styleCombo(box); return box; }
    protected JButton createActionButton(String text) { JButton button = new JButton(text); Theme.styleButton(button); return button; }
    protected void showFinalSuccess(String message) { JOptionPane.showMessageDialog(this, message, "Saved", JOptionPane.INFORMATION_MESSAGE); }
}
