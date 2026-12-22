package view.student;

import controller.student.StudentDashboardController;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import model.domain.student.Scholarship;
import model.repository.student.ScholarshipDataStore;
import view.shared.Sidebar;
import view.shared.Theme;

/** Student catalog for committee-posted, database-backed scholarship advertisements. */
public final class ViewAvailableScholarshipsFrame extends JFrame {
    private static final Color NAVY = new Color(16, 42, 67);
    private static final Color MUTED = new Color(100, 116, 135);
    private static final Color BORDER = new Color(210, 220, 230);

    private final ScholarshipDataStore dataStore;
    private final String studentId;
    private final List<Scholarship> scholarships = new ArrayList<>();
    private final JPanel cards = new JPanel();
    private final Timer listingRefreshTimer;

    public ViewAvailableScholarshipsFrame(ScholarshipDataStore store, String studentId) {
        this.dataStore = store == null ? ScholarshipDataStore.getInstance() : store;
        this.studentId = studentId == null ? "" : studentId.trim();

        setTitle("SMS - Available Scholarships");
        setSize(1100, 750);
        setMinimumSize(new Dimension(920, 620));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(Theme.systemHeader(() -> new StudentDashboard()), BorderLayout.NORTH);
        add(Sidebar.create(true, "View Available Scholarships",
            item -> new StudentDashboardController().openOption(item, this, this.dataStore, this.studentId)),
            BorderLayout.WEST);
        add(buildContent(), BorderLayout.CENTER);
        listingRefreshTimer = new Timer(60_000, event -> loadScholarships());
        listingRefreshTimer.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent event) {
                listingRefreshTimer.stop();
            }
        });
        setVisible(true);
        loadScholarships();
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(Theme.PAGE_BG);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        JLabel pageTitle = new JLabel("Available Scholarships");
        pageTitle.setFont(Theme.TITLE_FONT);
        pageTitle.setForeground(Theme.TEXT_MAIN);
        title.add(pageTitle);
        heading.add(title, BorderLayout.CENTER);

        content.add(heading, BorderLayout.NORTH);

        cards.setOpaque(false);
        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.PAGE_BG);
        content.add(scroll, BorderLayout.CENTER);

        return content;
    }

    private void loadScholarships() {
        showEmptyState("Loading scholarships...", "Loading committee advertisements.", false);
        new SwingWorker<List<Scholarship>, Void>() {
            @Override protected List<Scholarship> doInBackground() {
                return dataStore.getScholarshipListings();
            }

            @Override protected void done() {
                try {
                    scholarships.clear();
                    scholarships.addAll(get());
                    renderCards();
                } catch (Exception error) {
                    scholarships.clear();
                    showEmptyState("Scholarships could not be loaded", "Please try again later.", true);
                }
            }
        }.execute();
    }

    private void renderCards() {
        if (cards == null) return;
        cards.removeAll();
        int shown = 0;
        for (Scholarship scholarship : scholarships) {
            cards.add(buildCard(scholarship));
            cards.add(Box.createVerticalStrut(12));
            shown++;
        }
        if (shown == 0) {
            if (scholarships.isEmpty()) {
                showEmptyState("No available scholarships right now", "When the committee posts an advertisement, it will appear here with its poster and details.", false);
            }
        }
        cards.revalidate();
        cards.repaint();
    }

    private void showEmptyState(String heading, String description, boolean isError) {
        JPanel empty = new JPanel(new java.awt.GridBagLayout());
        empty.setOpaque(false);
        empty.setPreferredSize(new Dimension(520, 430));
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 500));
        empty.setAlignmentX(CENTER_ALIGNMENT);
        JPanel message = new JPanel();
        message.setOpaque(false);
        message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(heading, SwingConstants.CENTER);
        title.setAlignmentX(CENTER_ALIGNMENT);
        title.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 21));
        title.setForeground(isError ? new Color(180, 35, 35) : NAVY);
        JLabel detail = new JLabel("<html><div style='text-align:center;width:470px'>" + escapeHtml(description) + "</div></html>", SwingConstants.CENTER);
        detail.setAlignmentX(CENTER_ALIGNMENT);
        detail.setFont(Theme.INPUT_FONT);
        detail.setForeground(MUTED);
        message.add(title);
        message.add(Box.createVerticalStrut(10));
        message.add(detail);
        empty.add(message);
        cards.add(empty);
    }

    private JPanel buildCard(Scholarship scholarship) {
        JPanel card = new view.shared.RoundedPanel(new BorderLayout(18, 0), Color.WHITE,
            BORDER, 16, new java.awt.Insets(16, 18, 16, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        card.setAlignmentX(LEFT_ALIGNMENT);

        card.add(buildPosterPreview(scholarship), BorderLayout.WEST);

        JPanel details = new JPanel(new BorderLayout(0, 9));
        details.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        JLabel title = new JLabel(scholarship.getName());
        title.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 19));
        title.setForeground(NAVY);
        JLabel state = new JLabel(scholarship.isAdvertised() ? "OPEN" : "UPCOMING", SwingConstants.CENTER);
        state.setOpaque(true);
        state.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        state.setFont(new java.awt.Font(Theme.FONT_NAME, java.awt.Font.BOLD, 11));
        state.setForeground(scholarship.isAdvertised() ? new Color(4, 120, 87) : new Color(180, 83, 9));
        state.setBackground(scholarship.isAdvertised() ? new Color(236, 253, 245) : new Color(255, 251, 235));
        top.add(title, BorderLayout.CENTER);
        top.add(state, BorderLayout.EAST);
        details.add(top, BorderLayout.NORTH);

        JLabel summary = new JLabel("Category: " + scholarship.getCategory() + "    |    Program: "
            + scholarship.getProgram() + "    |    Deadline: " + scholarship.getDeadline());
        summary.setFont(Theme.INPUT_FONT);
        summary.setForeground(MUTED);
        JTextArea description = new JTextArea(formatCardDetails(scholarship.getEligibilityDetails()));
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setRows(3);
        description.setOpaque(false);
        description.setFont(Theme.INPUT_FONT);
        description.setForeground(Theme.TEXT_MAIN);
        JPanel middle = new JPanel(new BorderLayout(0, 6));
        middle.setOpaque(false);
        middle.add(summary, BorderLayout.NORTH);
        middle.add(description, BorderLayout.CENTER);
        details.add(middle, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton posterButton = new JButton("View Poster");
        posterButton.setFont(Theme.BUTTON_FONT);
        posterButton.addActionListener(event -> openPoster(scholarship));
        actions.add(posterButton);
        details.add(actions, BorderLayout.SOUTH);
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private String formatCardDetails(String text) {
        if (text == null || text.isBlank()) return "";
        int awardAmountIndex = text.indexOf("\nAward Amount:");
        String description = awardAmountIndex < 0 ? text.trim() : text.substring(0, awardAmountIndex).trim();
        String awardAmount = awardAmountIndex < 0 ? "" : text.substring(awardAmountIndex + 1).trim();
        StringBuilder formatted = new StringBuilder();
        if (!description.isEmpty()) formatted.append("Details: ").append(description);
        if (!awardAmount.isEmpty()) {
            if (formatted.length() > 0) formatted.append('\n');
            formatted.append(awardAmount);
        }
        return formatted.toString();
    }

    private static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JPanel buildPosterPreview(Scholarship scholarship) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(248, 250, 252));
        panel.setBorder(BorderFactory.createLineBorder(BORDER));
        panel.setPreferredSize(new Dimension(190, 155));
        File poster = new File(scholarship.getPosterPath());
        if (poster.isFile() && poster.canRead()
                && (poster.getName().toLowerCase().endsWith(".png")
                    || poster.getName().toLowerCase().endsWith(".jpg")
                    || poster.getName().toLowerCase().endsWith(".jpeg"))) {
            try {
                Image image = ImageIO.read(poster);
                if (image != null) {
                    double scale = Math.min(180.0 / image.getWidth(null), 145.0 / image.getHeight(null));
                    Image thumbnail = image.getScaledInstance(
                        Math.max(1, (int) (image.getWidth(null) * scale)),
                        Math.max(1, (int) (image.getHeight(null) * scale)), Image.SCALE_SMOOTH);
                    panel.add(new JLabel(new javax.swing.ImageIcon(thumbnail), SwingConstants.CENTER), BorderLayout.CENTER);
                    return panel;
                }
            } catch (Exception ignored) { }
        }
        JLabel placeholder = new JLabel(poster.getName().toLowerCase().endsWith(".pdf") ? "PDF poster" : "Poster preview", SwingConstants.CENTER);
        placeholder.setFont(Theme.LABEL_FONT);
        placeholder.setForeground(MUTED);
        panel.add(placeholder, BorderLayout.CENTER);
        return panel;
    }

    private void openPoster(Scholarship scholarship) {
        File poster = new File(scholarship.getPosterPath());
        try {
            if (!poster.isFile() || !poster.canRead()) {
                JOptionPane.showMessageDialog(this, "The poster file is not available on this computer.", "Poster unavailable", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                JOptionPane.showMessageDialog(this, "This computer cannot open poster files.", "Cannot open poster", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            Desktop.getDesktop().open(poster);
        } catch (Exception error) {
            JOptionPane.showMessageDialog(this, "Could not open the poster file.", "Poster error", JOptionPane.WARNING_MESSAGE);
        }
    }
}
