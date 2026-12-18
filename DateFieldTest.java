import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

// Console test for DateField. The calendar buttons are clicked by a timer, so no one has to click.
public class DateFieldTest {

    static int failures = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            failures++;
        }
    }

    static JButton find(Container c, String text) {
        for (Component child : c.getComponents()) {
            if (child instanceof JButton && ((JButton) child).getText().equals(text)) {
                return (JButton) child;
            }
            if (child instanceof Container) {
                JButton found = find((Container) child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    static JDialog openDialog() {
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog && w.isVisible()) {
                return (JDialog) w;
            }
        }
        return null;
    }

    // Opens the calendar of the field and presses the given buttons, one after the other
    static void use(DateField f, String... buttons) throws Exception {
        int[] next = {0};
        Timer timer = new Timer(200, null);
        timer.addActionListener(e -> {
            JDialog d = openDialog();
            if (d == null) {
                return;
            }
            JButton b = next[0] < buttons.length ? find(d.getContentPane(), buttons[next[0]]) : null;
            if (b == null) {
                d.dispose();
                timer.stop();
                return;
            }
            next[0]++;
            b.doClick();
            if (openDialog() == null) {
                timer.stop();
            }
        });
        timer.start();
        SwingUtilities.invokeAndWait(f::pickDate);
        timer.stop();
    }

    public static void main(String[] args) throws Exception {
        DateField f = new DateField(true);
        check("cannot be typed in", !f.isEditable());
        check("empty field has no date", f.getDate() == null);
        f.setText("2026-03-10");
        check("getDate reads the text", f.getDate().equals(LocalDate.of(2026, 3, 10)));
        f.setText("junk");
        check("bad text gives no date", f.getDate() == null);

        f.setText("2026-03-10");
        use(f, "15");
        check("clicking a day sets the date", f.getText().equals("2026-03-15"));

        use(f, ">", "1");
        check("next month button works", f.getText().equals("2026-04-01"));
        use(f, "<<", "<", "28");
        check("previous year and month buttons work", f.getText().equals("2025-03-28"));
        use(f, ">>", ">>", "2");
        check("year buttons cross years", f.getText().equals("2027-03-02"));

        f.setText("2024-02-10");
        use(f, "29");
        check("leap day exists", f.getText().equals("2024-02-29"));
        f.setText("2026-02-10");
        use(f, "29");
        check("no 29 February in 2026 (cancelled, unchanged)", f.getText().equals("2026-02-10"));

        use(f, "Cancel");
        check("cancel keeps the date", f.getText().equals("2026-02-10"));
        use(f, "Clear");
        check("clear empties an optional field", f.getText().isEmpty());
        use(f, "Today");
        check("empty field: Today picks today", f.getText().equals(LocalDate.now().toString()));

        DateField required = new DateField(false);
        required.setText("2026-05-05");
        use(required, "Clear");
        check("required field has no Clear button", required.getText().equals("2026-05-05"));
        use(required, "Today");
        check("required field can pick today", required.getText().equals(LocalDate.now().toString()));

        System.out.println(failures == 0 ? "ALL GOOD" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
