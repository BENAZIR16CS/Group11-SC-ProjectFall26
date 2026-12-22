package view.shared;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import controller.committee.CommitteeDashboardController;
import controller.student.StudentDashboardController;
import view.auth.Login;

/** Builds the shared layout used by the student and committee dashboards. */
public class DashboardFrame extends SmsScreenTemplate {
    private final JLabel message = new JLabel("Choose an option to see what is available.");
    private final String[][] options;
    private final boolean studentDashboard;

    protected DashboardFrame(String heading, String[][] options, boolean studentDashboard) {
        super(heading);
        this.options = options;
        this.studentDashboard = studentDashboard;
        add(Sidebar.create(), BorderLayout.WEST);
        add(buildPage(heading), BorderLayout.CENTER);
        setVisible(true);
    }

    private JPanel buildPage(String heading) {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(Theme.PAGE_BG);
        page.setBorder(BorderFactory.createEmptyBorder(28, 30, 24, 30));

        JLabel title = new JLabel("Welcome");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT_MAIN);

        JLabel subtitle = new JLabel(heading + ": choose one of the options below.");
        subtitle.setFont(Theme.INPUT_FONT);
        subtitle.setForeground(Theme.TEXT_MUTED);

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        titleBlock.add(title);
        titleBlock.add(subtitle);

        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.add(BackButton.create(this::goBackToLogin), BorderLayout.WEST);
        header.add(titleBlock, BorderLayout.CENTER);
        page.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(0, 2, 16, 16));
        cards.setOpaque(false);
        for (String[] option : options) {
            cards.add(buildCard(option[0], option[1]));
        }
        page.add(cards, BorderLayout.CENTER);

        message.setFont(Theme.INPUT_FONT);
        message.setForeground(Theme.TEXT_MUTED);
        page.add(message, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildCard(String title, String description) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER_CLR),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JLabel cardTitle = new JLabel(title);
        cardTitle.setFont(Theme.LABEL_FONT);
        cardTitle.setForeground(Theme.TEXT_MAIN);

        JLabel cardDescription = new JLabel(
            "<html><div style='width:230px'>" + description + "</div></html>"
        );
        cardDescription.setFont(Theme.INPUT_FONT);
        cardDescription.setForeground(Theme.TEXT_MUTED);

        JButton openButton = new JButton("Open");
        Theme.styleButton(openButton);
        openButton.addActionListener(event -> openOption(title));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(openButton);

        card.add(cardTitle, BorderLayout.NORTH);
        card.add(cardDescription, BorderLayout.CENTER);
        card.add(buttonRow, BorderLayout.SOUTH);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(300, 145));
        return card;
    }

    private void goBackToLogin() {
        if (studentDashboard) {
            new StudentDashboardController().goBack(this);
        } else {
            new CommitteeDashboardController().goBack(this);
        }
    }

    private void openOption(String title) {
        if (studentDashboard) {
            new StudentDashboardController().openOption(title, this);
        } else {
            new CommitteeDashboardController().openOption(title, this);
        }
    }

    public void showMessage(String text) {
        message.setText(text);
    }
}

