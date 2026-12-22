 package app;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import view.auth.Login;

/** Starts the first screen of the Scholarship Management System. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // Swing will use its default style if this one is unavailable.
            }

            new Login();
        });
    } 
}
