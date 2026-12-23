package preview;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import view.auth.Login;
import view.auth.Registration;
import view.committee.CommitteeDashboard;
import view.shared.SmsScreenTemplate;
import view.shared.Theme;
import view.student.CheckEligibility;
import view.student.StudentDashboard;

/** Opens the five screens we are working on from one simple menu. */
public class ScreenPreview extends SmsScreenTemplate {
    public ScreenPreview() {
        super("Screen Preview");
        setSize(560, 540);

        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));

        JLabel title = new JLabel("Choose a screen to open", SwingConstants.CENTER);
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);
        page.add(title, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 10));
        buttons.setOpaque(false);
        buttons.add(screenButton("Login", () -> new Login()));
        buttons.add(screenButton("Registration", () -> new Registration()));
        buttons.add(screenButton("Eligibility", () -> new CheckEligibility()));
        buttons.add(screenButton("Student Dashboard", () -> new StudentDashboard()));
        buttons.add(screenButton("Committee Dashboard", () -> new CommitteeDashboard()));
        page.add(buttons, BorderLayout.CENTER);

        JLabel note = new JLabel("The preview menu stays open while you view a screen.", SwingConstants.CENTER);
        note.setFont(Theme.INPUT_FONT);
        note.setForeground(Theme.TEXT_MUTED);
        page.add(note, BorderLayout.SOUTH);

        setContentPane(page);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JButton screenButton(String title, Runnable openScreen) {
        JButton button = new JButton("Open " + title);
        Theme.styleButton(button);
        button.addActionListener(event -> openScreen.run());
        return button;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ScreenPreview::new);
    }
}
