package view.shared.committee;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import view.committee.CommitteeDashboard;

/** Shared committee navigation. Profile is omitted from every screen. */
public final class PortalSidebar extends JPanel {
    public PortalSidebar(String selectedItem, JFrame owner) {
        setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
        setBackground(Theme.SIDEBAR);
        setPreferredSize(Theme.SIDEBAR_SIZE);
        setBorder(BorderFactory.createEmptyBorder(34, 12, 15, 12));

        String[] items = {"Advertise Scholarships", "Verify Applications", "Schedule Interviews", "Conduct Interviews"};
        for (String text : items) {
            boolean selected = text.equals(selectedItem);
            JButton button = createMenuButton(text, selected);
            // Route implemented menu items through the shared screen navigator.
            if (!selected && text.equals("Advertise Scholarships")) {
                button.addActionListener(event -> ScreenNavigator.open(owner, "sms.advertise.Main"));
            } else if (!selected && text.equals("Verify Applications")) {
                button.addActionListener(event -> ScreenNavigator.open(owner, "sms.verify.Main"));
            } else if (!selected && text.equals("Schedule Interviews")) {
                button.addActionListener(event -> ScreenNavigator.open(owner, "sms.schedule.Main"));
            } else if (!selected && text.equals("Conduct Interviews")) {
                button.addActionListener(event -> ScreenNavigator.open(owner, "sms.conduct.Main"));
            }
            add(button);
        }
        add(javax.swing.Box.createVerticalGlue());
        JButton backToDashboard = createMenuButton("← Back to Dashboard", false);
        backToDashboard.addActionListener(event -> {
            new CommitteeDashboard();
            owner.dispose();
        });
        add(backToDashboard);
        JButton logOut = createMenuButton("Log Out", false);
        logOut.addActionListener(event -> owner.dispose());
        add(logOut);
    }

    private JButton createMenuButton(String text, boolean selected) {
        // Hover gives feedback, while the current screen keeps its selected color.
        JButton button = new JButton(text);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        button.setAlignmentX(CENTER_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setBackground(selected ? Theme.ACCENT : Theme.SIDEBAR);
        button.setForeground(Color.WHITE);
        button.setFont(selected ? Theme.BUTTON_FONT : Theme.INPUT_FONT);
        button.setBorder(BorderFactory.createEmptyBorder(13, 6, 13, 6));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) { button.setBackground(Theme.ACCENT); }
            @Override public void mouseExited(MouseEvent event) { button.setBackground(selected ? Theme.ACCENT : Theme.SIDEBAR); }
        });
        return button;
    }
}
