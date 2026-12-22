package view.shared;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** One consistent, clickable navigation sidebar with role-specific menu items. */
public final class Sidebar extends JPanel {
    public static final int WIDTH = 250;

    private Sidebar(boolean student, String selectedItem, Consumer<String> onSelect) {
        setLayout(new BorderLayout());
        setBackground(Theme.PRIMARY);
        setPreferredSize(new Dimension(WIDTH, 0));

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Theme.PRIMARY);
        menu.setBorder(BorderFactory.createEmptyBorder(30, 16, 16, 16));

        javax.swing.JLabel logo = new javax.swing.JLabel("SMS");
        logo.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 32));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(logo);
        menu.add(Box.createVerticalStrut(28));

        String[] items = student
            ? new String[] { "Dashboard", "View Available Scholarships", "Check Eligibility Criteria", "Submit Application", "Track Application", "Request Feedback" }
            : new String[] { "Dashboard", "Advertise Scholarships", "Verify Applications", "Schedule Interviews", "Conduct Interviews", "Give Feedback" };

        for (String item : items) {
            boolean selected = item.equals(selectedItem);
            JButton button = menuButton(item, selected);
            button.addActionListener(event -> {
                if (!selected && onSelect != null) onSelect.accept(item);
            });
            menu.add(button);
            menu.add(Box.createVerticalStrut(5));
        }

        add(menu, BorderLayout.NORTH);

        JButton logOut = menuButton("Log Out", false);
        logOut.addActionListener(event -> {
            if (onSelect != null) onSelect.accept("Log Out");
        });
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 16, 18, 16));
        footer.add(logOut, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private static JButton menuButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.setPreferredSize(new Dimension(WIDTH - 32, 46));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 8));
        button.setBackground(selected ? Theme.ACCENT : Theme.PRIMARY);
        button.setForeground(Color.WHITE);
        button.setFont(selected ? Theme.BUTTON_FONT : Theme.INPUT_FONT);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) {
                if (!selected) button.setBackground(Theme.ACCENT);
            }
            @Override public void mouseExited(MouseEvent event) {
                button.setBackground(selected ? Theme.ACCENT : Theme.PRIMARY);
            }
        });
        return button;
    }

    public static Sidebar create(boolean student, String selectedItem, Consumer<String> onSelect) {
        return new Sidebar(student, selectedItem, onSelect);
    }

    public static Sidebar create(boolean student, Consumer<String> onSelect) {
        return create(student, "Dashboard", onSelect);
    }

    /** Installs the student navigation around an existing frame's content. */
    public static void install(javax.swing.JFrame frame, String selectedItem, Consumer<String> onSelect) {
        java.awt.Container oldContents = frame.getContentPane();
        JPanel page = new JPanel(new BorderLayout());
        page.add(create(true, selectedItem, onSelect), BorderLayout.WEST);
        page.add(oldContents, BorderLayout.CENTER);
        frame.setContentPane(page);
        frame.revalidate();
        frame.repaint();
    }
}
