package sms.verify;

import sms.common.Theme;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts Verify Applications and connects the View to its Controller. */
public final class Main {
    private Main() { }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createWindow().setVisible(true));
    }
    /** Factory method used by the shared sidebar to open this screen. */
    public static VerifyApplicationsView createWindow() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        VerifyApplicationsController controller = new VerifyApplicationsController();
        return new VerifyApplicationsView(controller);
    }
}
