package view.student;

import controller.student.StudentDashboardController;
import view.shared.Sidebar;
import view.shared.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Inline guidance shown when a student opens Submit Application before checking eligibility. */
public final class EligibilityRequiredFrame extends JFrame {
    public EligibilityRequiredFrame(String studentId) {
        setTitle("SMS - Eligibility Check Required");
        setSize(1000, 700);
        setMinimumSize(new Dimension(800, 560));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(Theme.systemHeader(() -> {
            new StudentDashboard();
            dispose();
        }), BorderLayout.NORTH);
        add(Sidebar.create(true, "Submit Application", item ->
            new StudentDashboardController().openOption(item, this, null, studentId)), BorderLayout.WEST);

        JPanel page = new JPanel(new java.awt.GridBagLayout());
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(32, 36, 32, 36));
        JPanel card = new JPanel(new BorderLayout(0, 18));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 220, 230)),
            BorderFactory.createEmptyBorder(36, 42, 36, 42)));
        card.setPreferredSize(new Dimension(640, 300));

        JLabel title = new JLabel("Check your eligibility before applying");
        title.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 24));
        title.setForeground(Theme.TEXT_MAIN);
        JLabel message = new JLabel("<html><div style='text-align:center;width:530px'>"
            + "Before you can submit an application, first check which scholarship category you qualify for."
            + "</div></html>");
        message.setFont(Theme.INPUT_FONT);
        message.setForeground(new Color(100, 116, 139));

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        title.setHorizontalAlignment(JLabel.CENTER);
        message.setHorizontalAlignment(JLabel.CENTER);
        center.add(title, BorderLayout.NORTH);
        center.add(message, BorderLayout.CENTER);
        JButton checkButton = new JButton("Check Eligibility Criteria");
        Theme.styleButton(checkButton);
        checkButton.addActionListener(event -> {
            new CheckEligibility();
            dispose();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER));
        actions.setOpaque(false);
        actions.add(checkButton);

        card.add(center, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card);
        add(page, BorderLayout.CENTER);
        setVisible(true);
    }
}
