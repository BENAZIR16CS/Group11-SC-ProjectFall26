package sms.common;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Shared full-width navbar with a centered system title. */
public final class PortalHeader extends JPanel {
    public PortalHeader() {
        // The center title stays centered even when the right-side member name changes.
        setLayout(new BorderLayout());
        setBackground(Theme.NAVBAR);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel title = new JLabel("SCHOLARSHIP MANAGEMENT SYSTEM", SwingConstants.CENTER);
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Color.WHITE);
        add(title, BorderLayout.CENTER);
    }
}
