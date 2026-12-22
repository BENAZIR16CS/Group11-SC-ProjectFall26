import model.ScholarshipDataStore;
import view.*;
import javax.swing.*;
import java.awt.*;

// Launcher for the 3 assigned MVC screens connected to XAMPP (MySQL) via JDBC
public class Main extends JFrame {

    private static final Color NAVY = new Color(16, 42, 67);
    private static final Color BG_LIGHT = new Color(244, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(220, 227, 236);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    public Main() {
        ScholarshipDataStore dataStore = ScholarshipDataStore.getInstance();
        String defaultStudentId = "S-2026-014";

        setTitle("Scholarship Module - Screen Launcher");
        setSize(760, 320);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JLabel title = new JLabel("Scholarship Application Screens (XAMPP MySQL)");
        title.setFont(new Font("Arial", Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 3, 14, 14));
        grid.setBackground(BG_LIGHT);
        grid.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        grid.add(createCard(
            "1. Submit Application (UC-5)",
            "Student application form saving directly to MySQL.",
            "Open Submit Application",
            () -> new SubmitApplicationFrame(dataStore, defaultStudentId)
        ));
        grid.add(createCard(
            "2. Track Application (UC-6 / UC-7)",
            "Lookup live application status from MySQL.",
            "Open Track Application",
            () -> new TrackApplicationFrame(dataStore, defaultStudentId)
        ));
        grid.add(createCard(
            "3. View Feedback (UC-12)",
            "Review committee feedback stored in MySQL.",
            "Open View Feedback",
            () -> new ViewFeedbackFrame(dataStore, "S-2026-015")
        ));

        add(grid, BorderLayout.CENTER);
        setVisible(true);
    }

    private JPanel createCard(String heading, String summary, String btnText, Runnable onOpen) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_GRAY),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        JLabel titleLabel = new JLabel(heading);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 13));
        titleLabel.setForeground(NAVY);
        card.add(titleLabel, BorderLayout.NORTH);

        JLabel descLabel = new JLabel("<html>" + summary + "</html>");
        descLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        descLabel.setForeground(TEXT_MUTED);
        card.add(descLabel, BorderLayout.CENTER);

        JButton btn = new JButton(btnText);
        btn.setFont(new Font("Arial", Font.BOLD, 12));
        btn.setBackground(NAVY);
        btn.setForeground(Color.WHITE);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.addActionListener(e -> onOpen.run());
        card.add(btn, BorderLayout.SOUTH);

        return card;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main());
    }
}
