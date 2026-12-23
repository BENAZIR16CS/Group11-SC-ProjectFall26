package sms.advertise;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;

/** Starts Advertise Scholarship and connects the View to its Controller. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createWindow().setVisible(true));
    }

    /** Factory method used by the shared sidebar when changing screens. */
    public static AdvertiseScholarshipView createWindow() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        AdvertiseScholarshipView view = new AdvertiseScholarshipView();
        AdvertiseScholarshipController controller = new AdvertiseScholarshipController(view);
        view.setController(controller);
        new Timer(30_000, event -> controller.refreshStatuses()).start();
        return view;
    }
}
