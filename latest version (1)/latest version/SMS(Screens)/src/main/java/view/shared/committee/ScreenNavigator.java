package view.shared.committee;

import java.lang.reflect.Method;
import javax.swing.JFrame;
import javax.swing.JOptionPane;

/** Opens a use-case screen while keeping the navigation logic in one shared place. */
final class ScreenNavigator {
    private ScreenNavigator() { }

    static void open(JFrame current, String mainClassName) {
        try {
            // Each screen exposes createWindow(), so shared navigation does not depend on its internals.
            Class<?> mainClass = Class.forName(mainClassName);
            Method createWindow = mainClass.getMethod("createWindow");
            JFrame next = (JFrame) createWindow.invoke(null);
            next.setVisible(true);
            current.dispose();
        } catch (Exception error) {
            JOptionPane.showMessageDialog(current,
                "Could not open this screen. Check that the use-case files are compiled.\n" + error.getMessage(),
                "Navigation Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
