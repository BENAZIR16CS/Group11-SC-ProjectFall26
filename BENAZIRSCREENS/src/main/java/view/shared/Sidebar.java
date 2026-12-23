package view.shared;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A simple left-side menu shown on dashboard screens. */
public class Sidebar {
    public static final int WIDTH = 250;

    private Sidebar() { }

    public static JPanel create() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.PRIMARY);
        side.setPreferredSize(new Dimension(WIDTH, 0));
        side.setBorder(BorderFactory.createEmptyBorder(38, 22, 20, 18));

        JLabel logo = new JLabel("SMS");
        logo.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 32));
        logo.setForeground(Color.WHITE);
        side.add(logo);
        side.add(Box.createVerticalStrut(32));

        addMenuLabel(side, "Dashboard");
        addMenuLabel(side, "Scholarships");
        addMenuLabel(side, "Applications");
        addMenuLabel(side, "Interviews");
        addMenuLabel(side, "Feedback");
        return side;
    }

    private static void addMenuLabel(JPanel side, String text) {
        JLabel item = new JLabel(text);
        item.setFont(Theme.INPUT_FONT);
        item.setForeground(Color.WHITE);
        item.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 4));
        side.add(item);
    }

    /** Adds the sidebar beside a screen's current contents. */
    public static void install(javax.swing.JFrame frame) {
        java.awt.Container oldContents = frame.getContentPane();
        JPanel page = new JPanel(new BorderLayout());
        page.add(create(), BorderLayout.WEST);
        page.add(oldContents, BorderLayout.CENTER);
        frame.setContentPane(page);
        frame.revalidate();
        frame.repaint();
    }
}
