package view.shared;

import java.awt.Color;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.border.Border;

/** Highlights empty required fields and restores their normal borders. */
public class FormFeedback {
    public static final Color ERROR_COLOR = new Color(180, 35, 35);

    private final Map<JComponent, Border> normalBorders = new IdentityHashMap<>();

    public boolean markMissing(JComponent field, boolean missing) {
        if (!normalBorders.containsKey(field)) {
            normalBorders.put(field, field.getBorder());
        }

        if (missing) {
            field.setBorder(BorderFactory.createLineBorder(ERROR_COLOR, 2));
        } else {
            field.setBorder(normalBorders.get(field));
        }

        return missing;
    }

    public void clearHighlights() {
        for (Map.Entry<JComponent, Border> entry : normalBorders.entrySet()) {
            entry.getKey().setBorder(entry.getValue());
        }
        normalBorders.clear();
    }
}
