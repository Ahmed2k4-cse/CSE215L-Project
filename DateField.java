import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// A date box the user cannot type in. Clicking it opens a calendar to pick the date.
// It is still a JTextField that holds the date as yyyy-mm-dd, so getText() and setText() work as before.
public class DateField extends JTextField {

    private final boolean optional;

    // An optional field can be emptied with the Clear button of the calendar (used by the filters)
    public DateField(boolean optional) {
        this.optional = optional;
        setEditable(false);
        setBackground(UIManager.getColor("TextField.background"));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Click to pick a date");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled()) {
                    pickDate();
                }
            }
        });
    }

    // The date in the box, or null when it is empty or not a real date
    public LocalDate getDate() {
        try {
            return LocalDate.parse(getText().trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Opens the calendar and puts the chosen date in the box
    void pickDate() {
        LocalDate current = getDate();
        Window owner = SwingUtilities.getWindowAncestor(this);
        CalendarDialog dialog = new CalendarDialog(owner, current == null ? LocalDate.now() : current,
                current, optional);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        if (dialog.cleared) {
            setText("");
        } else if (dialog.chosen != null) {
            setText(dialog.chosen.toString());
        }
    }

    // The calendar window: month by month, Monday first
    private static class CalendarDialog extends JDialog {
        private final LocalDate selectedDate;
        private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        private final JPanel days = new JPanel(new GridLayout(0, 7, 2, 2));
        private YearMonth shown;
        LocalDate chosen = null;
        boolean cleared = false;

        CalendarDialog(Window owner, LocalDate start, LocalDate selectedDate, boolean optional) {
            super(owner, "Pick a date", Dialog.ModalityType.APPLICATION_MODAL);
            this.selectedDate = selectedDate;
            this.shown = YearMonth.from(start);

            JButton prevYear = new JButton("<<");
            prevYear.addActionListener(e -> showMonth(shown.minusYears(1)));
            JButton prevMonth = new JButton("<");
            prevMonth.addActionListener(e -> showMonth(shown.minusMonths(1)));
            JButton nextMonth = new JButton(">");
            nextMonth.addActionListener(e -> showMonth(shown.plusMonths(1)));
            JButton nextYear = new JButton(">>");
            nextYear.addActionListener(e -> showMonth(shown.plusYears(1)));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
            left.add(prevYear);
            left.add(prevMonth);
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
            right.add(nextMonth);
            right.add(nextYear);
            JPanel header = new JPanel(new BorderLayout());
            header.add(left, BorderLayout.WEST);
            header.add(monthLabel, BorderLayout.CENTER);
            header.add(right, BorderLayout.EAST);

            JButton todayButton = new JButton("Today");
            todayButton.addActionListener(e -> choose(LocalDate.now()));
            JButton clearButton = new JButton("Clear");
            clearButton.addActionListener(e -> {
                cleared = true;
                dispose();
            });
            JButton cancelButton = new JButton("Cancel");
            cancelButton.addActionListener(e -> dispose());
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
            footer.add(todayButton);
            if (optional) {
                footer.add(clearButton);
            }
            footer.add(cancelButton);

            JPanel content = new JPanel(new BorderLayout(0, 6));
            content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            content.add(header, BorderLayout.NORTH);
            content.add(days, BorderLayout.CENTER);
            content.add(footer, BorderLayout.SOUTH);
            setContentPane(content);

            showMonth(shown);
            setResizable(false);
            pack();
        }

        // Fills the grid with the weekday names and the days of the month
        private void showMonth(YearMonth month) {
            shown = month;
            monthLabel.setText(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + month.getYear());
            days.removeAll();
            for (DayOfWeek d : DayOfWeek.values()) {
                JLabel name = new JLabel(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        SwingConstants.CENTER);
                name.setFont(name.getFont().deriveFont(Font.BOLD));
                days.add(name);
            }
            // Empty cells before the 1st (the week starts on Monday)
            int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
            for (int i = 0; i < offset; i++) {
                days.add(new JLabel(""));
            }
            LocalDate today = LocalDate.now();
            for (int day = 1; day <= month.lengthOfMonth(); day++) {
                LocalDate date = month.atDay(day);
                JButton button = new JButton(String.valueOf(day));
                button.setMargin(new java.awt.Insets(4, 4, 4, 4));
                button.setOpaque(true);
                if (date.equals(selectedDate)) {
                    button.setBackground(new Color(120, 170, 235));
                } else if (date.equals(today)) {
                    button.setFont(button.getFont().deriveFont(Font.BOLD));
                    button.setBorder(BorderFactory.createLineBorder(new Color(60, 120, 200), 2));
                }
                button.addActionListener(e -> choose(date));
                days.add(button);
            }
            days.revalidate();
            days.repaint();
            pack();
        }

        private void choose(LocalDate date) {
            chosen = date;
            dispose();
        }
    }
}
