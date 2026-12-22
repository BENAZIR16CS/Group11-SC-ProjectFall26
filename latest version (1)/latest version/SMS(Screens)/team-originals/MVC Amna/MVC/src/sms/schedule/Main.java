package sms.schedule;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts the Schedule Interviews View with its Controller. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createWindow().setVisible(true));
    }

    /** Shared sidebar uses this factory to open the schedule screen. */
    public static ScheduleInterviewsView createWindow() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        return new ScheduleInterviewsView(new ScheduleInterviewsController());
    }
}
