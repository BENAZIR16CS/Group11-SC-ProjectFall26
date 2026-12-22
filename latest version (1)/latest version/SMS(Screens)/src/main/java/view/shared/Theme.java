package view.shared;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Cursor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import java.awt.Insets;
import model.repository.UserStore;

/** Shared colors and simple styles for the SMS screens. */
public final class Theme {
    public static final Color PRIMARY = new Color(18, 49, 72);
    public static final Color NAVBAR = new Color(31, 91, 121);
    public static final Color ACCENT = new Color(43, 125, 158);
    public static final Color PAGE_BG = new Color(244, 247, 250);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_MAIN = new Color(38, 50, 56);
    public static final Color TEXT_MUTED = new Color(100, 119, 135);
    public static final Color ON_DARK_MUTED = new Color(185, 199, 212);
    public static final Color BORDER_CLR = new Color(201, 211, 220);

    public static final String FONT_NAME = "Segoe UI";
    public static final Font TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 24);
    public static final Font LABEL_FONT = new Font(FONT_NAME, Font.BOLD, 14);
    public static final Font INPUT_FONT = new Font(FONT_NAME, Font.PLAIN, 14);
    public static final Font BUTTON_FONT = new Font(FONT_NAME, Font.BOLD, 14);
    public static final Dimension INPUT_SIZE = new Dimension(320, 40);

    private Theme() { }

    /** Sets the common size, background, and layout for a window. */
    public static void setupFrame(JFrame frame, String title) {
        frame.setTitle(title);
        frame.setSize(1100, 750);
        frame.setMinimumSize(new Dimension(900, 620));
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(PAGE_BG);
    }

    /** Makes the navy title bar used at the top of a screen. */
    public static JPanel header(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(NAVBAR);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setForeground(Color.WHITE);
        panel.add(titleLabel, BorderLayout.CENTER);
        return panel;
    }

    /** Makes the consistent full-width system header used by every screen. */
    public static JPanel systemHeader(Runnable backAction) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(NAVBAR);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(120, 38));
        if (backAction != null) {
            JButton back = new JButton("← Back");
            back.setFont(INPUT_FONT);
            back.setForeground(Color.WHITE);
            back.setContentAreaFilled(false);
            back.setBorderPainted(false);
            back.setFocusPainted(false);
            back.setMargin(new Insets(0, 4, 0, 4));
            back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            back.setToolTipText("Go back");
            back.addActionListener(event -> backAction.run());
            left.add(back, BorderLayout.WEST);
        }
        panel.add(left, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setLayout(new javax.swing.BoxLayout(right, javax.swing.BoxLayout.Y_AXIS));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(240, 38));
        UserStore.User user = UserStore.currentUser;
        if (user != null) {
            JLabel nameLabel = new JLabel(user.name == null || user.name.isBlank() ? "Account" : user.name);
            nameLabel.setFont(new Font(FONT_NAME, Font.BOLD, 13));
            nameLabel.setForeground(Color.WHITE);
            nameLabel.setAlignmentX(java.awt.Component.RIGHT_ALIGNMENT);

            String identity = user.studentId == null || user.studentId.isBlank()
                ? "ID: " + user.userId : "ID: " + user.studentId;
            JLabel identityLabel = new JLabel(identity);
            identityLabel.setFont(new Font(FONT_NAME, Font.PLAIN, 11));
            identityLabel.setForeground(ON_DARK_MUTED);
            identityLabel.setAlignmentX(java.awt.Component.RIGHT_ALIGNMENT);
            right.add(nameLabel);
            right.add(identityLabel);
        }
        panel.add(right, BorderLayout.EAST);

        JLabel titleLabel = new JLabel("SCHOLARSHIP MANAGEMENT SYSTEM", SwingConstants.CENTER);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setForeground(Color.WHITE);
        panel.add(titleLabel, BorderLayout.CENTER);
        return panel;
    }

    /** Makes a white panel with a light border and space around its contents. */
    public static JPanel card() {
        return new RoundedPanel(new java.awt.BorderLayout(), CARD_BG, BORDER_CLR, 16,
            new Insets(20, 24, 20, 24));
    }

    /** Styles a text box or password box. */
    public static void styleText(JTextField field) {
        field.setFont(INPUT_FONT);
        field.setForeground(TEXT_MAIN);
        field.setBackground(CARD_BG);
        field.setPreferredSize(INPUT_SIZE);
        field.setMargin(new Insets(4, 8, 4, 8));
        field.setBorder(inputBorder());
    }

    /** Styles a drop-down list. */
    public static void styleCombo(JComboBox<?> combo) {
        combo.setFont(INPUT_FONT);
        combo.setForeground(TEXT_MAIN);
        combo.setBackground(CARD_BG);
        combo.setPreferredSize(INPUT_SIZE);
    }

    /** Styles a blue action button. */
    public static void styleButton(JButton button) {
        button.setFont(BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(ACCENT);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Styles a button that looks like a text link. */
    public static void styleLink(JButton button) {
        button.setFont(INPUT_FONT);
        button.setForeground(ACCENT);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Makes the border used around input boxes. */
    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        );
    }

    /** Makes a field label. */
    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_MAIN);
        return label;
    }
}
