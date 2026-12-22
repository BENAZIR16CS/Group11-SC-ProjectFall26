package sms.conduct;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts Conduct Interviews and connects its View with the Controller. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createWindow().setVisible(true));
    }

    /** Shared sidebar calls this factory to open the Conduct screen. */
    public static ConductInterviewsView createWindow() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        return new ConductInterviewsView(new ConductInterviewsController());
    }
}
