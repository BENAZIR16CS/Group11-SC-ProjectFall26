package sms.common;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Reusable calendar field used to choose an application date. */
public final class CalendarDatePicker extends JPanel {
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private LocalDate date;
    private final JTextField display = new JTextField();

    public CalendarDatePicker(LocalDate initialDate) {
        super(new BorderLayout(5, 0));
        setOpaque(false);
        setDate(initialDate);
        display.setEditable(false);
        display.setFont(Theme.INPUT_FONT);
        display.setBackground(Theme.CARD_BG);
        display.setBorder(Theme.inputBorder());
        JButton calendarButton = new JButton("▦");
        calendarButton.setToolTipText("Choose date from calendar");
        calendarButton.addActionListener(event -> openCalendar());
        add(display, BorderLayout.CENTER);
        add(calendarButton, BorderLayout.EAST);
    }

    /** Enables or disables both the displayed date and its calendar button together. */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (display != null) display.setEnabled(enabled);
        for (java.awt.Component child : getComponents()) child.setEnabled(enabled);
    }

    public LocalDate getDate() { return date; }

    public void setDate(LocalDate selectedDate) {
        if (selectedDate == null) return;
        date = selectedDate;
        display.setText(date.format(DISPLAY_FORMAT));
    }

    private void openCalendar() {
        // A small built-in month view avoids requiring an external date-picker library.
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Choose Date", JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout(6, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        YearMonth[] visibleMonth = {YearMonth.from(date)};
        JPanel days = new JPanel(new GridLayout(0, 7, 3, 3));
        JLabel monthName = new JLabel("", SwingConstants.CENTER);
        JPanel monthBar = new JPanel(new BorderLayout());
        JButton previous = new JButton("‹"), next = new JButton("›");
        monthBar.add(previous, BorderLayout.WEST); monthBar.add(monthName, BorderLayout.CENTER); monthBar.add(next, BorderLayout.EAST);

        Runnable drawCalendar = () -> {
            monthName.setText(visibleMonth[0].getMonth() + " " + visibleMonth[0].getYear());
            days.removeAll();
            for (String day : new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}) days.add(new JLabel(day, SwingConstants.CENTER));
            int blanks = visibleMonth[0].atDay(1).getDayOfWeek().getValue() - 1;
            for (int i = 0; i < blanks; i++) days.add(new JLabel(""));
            for (int number = 1; number <= visibleMonth[0].lengthOfMonth(); number++) {
                LocalDate choice = visibleMonth[0].atDay(number);
                JButton dayButton = new JButton(String.valueOf(number));
                dayButton.addActionListener(event -> { setDate(choice); dialog.dispose(); });
                days.add(dayButton);
            }
            days.revalidate(); days.repaint();
        };
        previous.addActionListener(event -> { visibleMonth[0] = visibleMonth[0].minusMonths(1); drawCalendar.run(); });
        next.addActionListener(event -> { visibleMonth[0] = visibleMonth[0].plusMonths(1); drawCalendar.run(); });
        drawCalendar.run();
        content.add(monthBar, BorderLayout.NORTH); content.add(days, BorderLayout.CENTER);
        dialog.add(content); dialog.pack(); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }
}
