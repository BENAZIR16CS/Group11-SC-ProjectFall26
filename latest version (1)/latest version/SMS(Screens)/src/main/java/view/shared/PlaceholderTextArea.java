package view.shared;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.JTextArea;

/** A multiline prompt painted as a hint, never included in the text value. */
public class PlaceholderTextArea extends JTextArea {
    private final String placeholder;

    public PlaceholderTextArea(int rows, int columns, String placeholder) {
        super(rows, columns);
        this.placeholder = placeholder == null ? "" : placeholder;
        setMargin(new Insets(4, 8, 4, 8));
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (!placeholder.isEmpty() && getText().isEmpty() && !isFocusOwner()) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(135, 148, 160));
            Insets insets = getInsets();
            int y = insets.top + g.getFontMetrics(getFont()).getAscent();
            g.drawString(placeholder, insets.left + getMargin().left + 3, y);
            g.dispose();
        }
    }
}
