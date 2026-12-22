package view.shared;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Shared back control and themed header used by screens that need navigation. */
public final class BackButton {
    private BackButton() { }

    public static JButton create(Runnable action) {
        JButton button = new JButton("← Back");
        button.setFont(Theme.INPUT_FONT);
        button.setForeground(Theme.ACCENT);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setMargin(new Insets(0, 4, 0, 4));
        button.setPreferredSize(new Dimension(112, 34));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Go back");
        button.addActionListener(event -> action.run());
        return button;
    }

    /** Creates a title bar with the back action visually built into it. */
    public static JPanel header(String title, Runnable action) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.NAVBAR);
        header.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 22));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        JButton backButton = create(action);
        backButton.setForeground(Color.WHITE);
        left.add(backButton);
        left.setPreferredSize(new Dimension(120, 38));
        header.add(left, BorderLayout.WEST);

        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(Theme.TITLE_FONT);
        heading.setForeground(Color.WHITE);
        header.add(heading, BorderLayout.CENTER);
        return header;
    }
}
