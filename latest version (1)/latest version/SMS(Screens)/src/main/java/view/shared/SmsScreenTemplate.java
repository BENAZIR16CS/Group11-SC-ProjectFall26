package view.shared;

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

/** Shared Swing window setup and reusable controls for every SMS screen. */
public abstract class SmsScreenTemplate extends JFrame {
    protected final JPanel contentPanel = new JPanel(new GridBagLayout());
    private JPanel systemHeader;

    protected SmsScreenTemplate(String screenName) {
        Theme.setupFrame(this, "SMS - " + screenName);
        systemHeader = Theme.systemHeader(null);
        add(systemHeader, BorderLayout.NORTH);
        contentPanel.setBackground(Theme.PAGE_BG);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
    }

    /** Sets this screen's Back action while keeping the shared header layout. */
    protected void setHeaderBackAction(Runnable action) {
        remove(systemHeader);
        systemHeader = Theme.systemHeader(action);
        add(systemHeader, BorderLayout.NORTH);
        revalidate();
        repaint();
    }

    protected JPanel createCard(String headingText) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 16));

        JLabel heading = new JLabel(headingText, SwingConstants.CENTER);
        heading.setFont(Theme.TITLE_FONT);
        heading.setForeground(Theme.TEXT_MAIN);
        card.add(heading, BorderLayout.NORTH);
        card.setPreferredSize(new Dimension(520, 420));
        return card;
    }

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
