package view.shared;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** A lightweight panel with a softly rounded fill and border for portal cards. */
public class RoundedPanel extends JPanel {
    private final int arc;
    private final Color outline;

    public RoundedPanel(java.awt.LayoutManager layout, Color fill, Color outline, int arc, Insets padding) {
        super(layout);
        this.arc = arc;
        this.outline = outline;
        setBackground(fill);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(padding.top, padding.left, padding.bottom, padding.right));
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth() - 1;
        int height = getHeight() - 1;
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, width, height, arc, arc);
        if (outline != null) {
            g.setColor(outline);
            g.drawRoundRect(0, 0, width, height, arc, arc);
        }
        g.dispose();
    }
}
