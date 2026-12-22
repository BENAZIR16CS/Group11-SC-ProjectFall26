package view.shared.committee;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.Font;
import view.shared.BackButton;
import view.committee.CommitteeDashboard;
import model.repository.UserStore;

/** Shared full-width navbar with a centered system title. */
public final class PortalHeader extends JPanel {
    public PortalHeader(JFrame screen) {
        // The center title stays centered even when the right-side member name changes.
        setLayout(new BorderLayout());
        setBackground(Theme.NAVBAR);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JPanel backArea = new JPanel(new BorderLayout());
        backArea.setOpaque(false);
        javax.swing.JButton back = BackButton.create(() -> {
            new CommitteeDashboard();
            screen.dispose();
        });
        back.setForeground(Color.WHITE);
        back.setPreferredSize(new Dimension(150, 36));
        backArea.add(back, BorderLayout.WEST);
        add(backArea, BorderLayout.WEST);
        JPanel identity = new JPanel();
        identity.setLayout(new javax.swing.BoxLayout(identity, javax.swing.BoxLayout.Y_AXIS));
        identity.setOpaque(false);
        identity.setPreferredSize(new Dimension(220, 36));
        UserStore.User user = UserStore.currentUser;
        if (user != null) {
            JLabel name = new JLabel(user.name == null || user.name.isBlank() ? "Account" : user.name);
            name.setFont(new Font("Segoe UI", Font.BOLD, 13));
            name.setForeground(Color.WHITE);
            name.setAlignmentX(java.awt.Component.RIGHT_ALIGNMENT);
            JLabel id = new JLabel("ID: " + user.userId);
            id.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            id.setForeground(view.shared.Theme.ON_DARK_MUTED);
            id.setAlignmentX(java.awt.Component.RIGHT_ALIGNMENT);
            identity.add(name);
            identity.add(id);
        }
        add(identity, BorderLayout.EAST);
        JLabel title = new JLabel("SCHOLARSHIP MANAGEMENT SYSTEM", SwingConstants.CENTER);
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Color.WHITE);
        add(title, BorderLayout.CENTER);
    }
}
