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

/** Shared colors and simple styles for the SMS screens. */
public final class Theme {
    public static final Color PRIMARY = new Color(23, 50, 77);
    public static final Color ACCENT = new Color(36, 107, 158);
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
    public static final Dimension INPUT_SIZE = new Dimension(320, 36);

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
        panel.setBackground(PRIMARY);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setForeground(Color.WHITE);
        panel.add(titleLabel, BorderLayout.CENTER);
        return panel;
    }

    /** Makes a white panel with a light border and space around its contents. */
    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR),
            BorderFactory.createEmptyBorder(20, 24, 20, 24)
        ));
        return panel;
    }

    /** Styles a text box or password box. */
    public static void styleText(JTextField field) {
        field.setFont(INPUT_FONT);
        field.setForeground(TEXT_MAIN);
        field.setBackground(CARD_BG);
        field.setPreferredSize(INPUT_SIZE);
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
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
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
