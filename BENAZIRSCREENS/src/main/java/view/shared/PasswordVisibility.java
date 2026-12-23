package view.shared;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JPasswordField;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/** Builds a password field with a themed eye button to show or hide its text. */
public final class PasswordVisibility {
    private PasswordVisibility() { }

    public static JPanel withToggle(JPasswordField field) {
        JPanel input = new JPanel(new BorderLayout());
        input.setBackground(Theme.CARD_BG);
        input.setBorder(Theme.inputBorder());
        input.setPreferredSize(Theme.INPUT_SIZE);
        input.setMaximumSize(Theme.INPUT_SIZE);

        field.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        field.setBackground(Theme.CARD_BG);
        enableCopy(field);
        input.add(field, BorderLayout.CENTER);

        char hiddenEcho = field.getEchoChar();
        JButton toggle = new JButton(new EyeIcon(false));
        toggle.setToolTipText("Show password");
        toggle.setFocusable(false);
        toggle.setContentAreaFilled(false);
        toggle.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
        toggle.setPreferredSize(new Dimension(34, 28));
        toggle.addActionListener(event -> {
            boolean show = field.getEchoChar() != 0;
            field.setEchoChar(show ? (char) 0 : hiddenEcho);
            toggle.setIcon(new EyeIcon(show));
            toggle.setToolTipText(show ? "Hide password" : "Show password");
        });
        input.add(toggle, BorderLayout.EAST);
        return input;
    }

    /** Enables Ctrl+C and a right-click action because JPasswordField disables copying by default. */
    private static void enableCopy(JPasswordField field) {
        AbstractAction copyAction = new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                char[] password = field.getPassword();
                int start = field.getSelectionStart();
                int end = field.getSelectionEnd();
                StringSelection copied;
                if (start < end) {
                    copied = new StringSelection(new String(password, start, end - start));
                } else {
                    copied = new StringSelection(new String(password));
                }
                Arrays.fill(password, '\0');
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(copied, null);
            }
        };

        field.getInputMap(JComponent.WHEN_FOCUSED).put(
            KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK), "copyPassword"
        );
        field.getActionMap().put("copyPassword", copyAction);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem copyItem = new JMenuItem("Copy password");
        copyItem.addActionListener(copyAction);
        menu.add(copyItem);
        field.setComponentPopupMenu(menu);
    }

    private static final class EyeIcon implements Icon {
        private final boolean crossedOut;

        private EyeIcon(boolean crossedOut) {
            this.crossedOut = crossedOut;
        }

        @Override
        public int getIconWidth() { return 18; }

        @Override
        public int getIconHeight() { return 18; }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.TEXT_MUTED);
            g.setStroke(new BasicStroke(1.6f));
            g.drawOval(x + 2, y + 5, 14, 8);
            g.fillOval(x + 7, y + 7, 4, 4);
            if (crossedOut) {
                g.setColor(new Color(115, 130, 143));
                g.drawLine(x + 3, y + 15, x + 15, y + 3);
            }
            g.dispose();
        }
    }
}
