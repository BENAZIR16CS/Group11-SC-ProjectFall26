package sms.common;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;

/** Common colors, fonts, dimensions, and component helpers for every screen. */
public final class Theme {
    // Shared colors, fonts, sizes, and component styling for the whole portal.
    public static final Color SIDEBAR = new Color(23, 50, 77);
    public static final Color NAVBAR = new Color(31, 68, 101);
    public static final Color ACCENT = new Color(36, 107, 158);
    public static final Color PAGE_BG = new Color(244, 247, 250);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_MAIN = new Color(38, 50, 56);
    public static final Color TEXT_MUTED = new Color(100, 119, 135);
    public static final Color BORDER = new Color(213, 224, 232);
    public static final Color ERROR = new Color(190, 30, 30);
    public static final Color SUCCESS = new Color(46, 125, 91);

    public static final String FONT_NAME = "Segoe UI";
    public static final Font TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 24);
    public static final Font HEADING_FONT = new Font(FONT_NAME, Font.BOLD, 16);
    public static final Font LABEL_FONT = new Font(FONT_NAME, Font.BOLD, 14);
    public static final Font INPUT_FONT = new Font(FONT_NAME, Font.PLAIN, 14);
    public static final Font BUTTON_FONT = new Font(FONT_NAME, Font.BOLD, 14);

    public static final Dimension WINDOW_SIZE = new Dimension(1220, 820);
    public static final Dimension MIN_WINDOW_SIZE = new Dimension(1020, 700);
    public static final Dimension SIDEBAR_SIZE = new Dimension(245, 0);
    public static final Dimension INPUT_SIZE = new Dimension(320, 36);
    public static final Dimension BUTTON_SIZE = new Dimension(145, 38);

    private Theme() { }

    public static void setupFrame(JFrame frame, String screenName) {
        // Apply standard window settings before a View adds its use-case content.
        frame.setTitle("Scholarship Management System - " + screenName);
        frame.setSize(WINDOW_SIZE);
        frame.setMinimumSize(MIN_WINDOW_SIZE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new java.awt.BorderLayout());
        frame.getContentPane().setBackground(PAGE_BG);
    }

    public static JPanel card() {
        // White cards stand out from the shared light page background.
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(14, 18, 14, 18)));
        return panel;
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setForeground(TEXT_MAIN);
        return label;
    }

    public static void styleText(JTextField field) {
        field.setFont(INPUT_FONT);
        field.setForeground(TEXT_MAIN);
        field.setBackground(CARD_BG);
        field.setPreferredSize(INPUT_SIZE);
        field.setBorder(inputBorder());
    }

    public static void styleCombo(JComboBox<?> box) {
        box.setFont(INPUT_FONT);
        box.setForeground(TEXT_MAIN);
        box.setPreferredSize(INPUT_SIZE);
    }

    public static void styleButton(JButton button) {
        // Use one blue style for primary actions on every screen.
        button.setFont(BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(ACCENT);
        button.setPreferredSize(BUTTON_SIZE);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static void styleLink(JButton button) {
        button.setFont(INPUT_FONT);
        button.setForeground(ACCENT);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(4, 8, 4, 8));
    }
}
