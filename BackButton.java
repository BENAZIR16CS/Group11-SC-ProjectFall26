import java.awt.Color;
import java.awt.Cursor;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;

/** Adds a simple Back button to a window. */
public class BackButton {
    public static void addTo(JFrame frame) {
        addTo(frame, frame::dispose);
    }

    public static void addTo(JFrame frame, Runnable action) {
        JButton backButton = new JButton("← Back");
        backButton.setForeground(Color.WHITE);
        backButton.setBackground(Theme.ACCENT);
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setToolTipText("Go back");
        backButton.setBounds(12, 10, 92, 34);
        backButton.addActionListener(event -> action.run());
        frame.getLayeredPane().add(backButton, JLayeredPane.PALETTE_LAYER);
    }
}
