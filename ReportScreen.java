import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.format.TextStyle;
import java.time.Month;
import java.time.YearMonth;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

// Shows the report of a chosen month and exports that month's entries to a CSV file.
public class ReportScreen extends Screen {

    private final String username;
    private final ReportManager reports;

    private final JSpinner yearSpinner;
    private final JComboBox<String> monthBox = new JComboBox<>();
    private final JTextField fileField = new JTextField(24);
    private final JTextArea reportArea = new JTextArea();
    private boolean loading = false;

    public ReportScreen(String username, ReportManager reports) {
        super("Reports");
        this.username = username;
        this.reports = reports;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        YearMonth now = YearMonth.now();
        yearSpinner = new JSpinner(new SpinnerNumberModel(now.getYear(), 1900, 2200, 1));
        // No thousands separator in the year (2026, not 2,026)
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "#"));
        for (Month m : Month.values()) {
            monthBox.addItem(m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        monthBox.setSelectedIndex(now.getMonthValue() - 1);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Reports - " + username + "    Month:"));
        top.add(monthBox);
        top.add(new JLabel("Year:"));
        top.add(yearSpinner);
        add(top, BorderLayout.NORTH);

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        add(new JScrollPane(reportArea), BorderLayout.CENTER);

        JButton exportButton = new JButton("Export to CSV");
        exportButton.addActionListener(e -> onExport());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(new JLabel("File name:"));
        bottom.add(fileField);
        bottom.add(exportButton);
        add(bottom, BorderLayout.SOUTH);

        monthBox.addActionListener(e -> onMonthChanged());
        yearSpinner.addChangeListener(e -> onMonthChanged());

        fileField.setText(defaultFileName());
        refresh();
    }

    // Shows the chosen month again (it keeps the chosen month, so a tab reopened stays where it was)
    @Override
    public void refresh() {
        reportArea.setText(reports.buildMonthlyReport(username, chosenMonth()));
        reportArea.setCaretPosition(0);
    }

    // Exports the chosen month. An empty month gives a clear message and no file.
    void onExport() {
        YearMonth month = chosenMonth();
        try {
            int count = reports.countEntries(username, month);
            if (count == 0) {
                showMessage("There are no entries for " + month + ", so nothing was exported.");
                return;
            }
            String fileName = fileField.getText().trim();
            reports.exportCsv(username, month, fileName);
            showMessage("Exported " + count + (count == 1 ? " entry" : " entries") + " for " + month
                    + " to " + fileName + " (in the program's data folder).");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (DataFileException e) {
            showError("The file could not be saved: " + e.getMessage());
        }
    }

    private void onMonthChanged() {
        if (loading) {
            return;
        }
        fileField.setText(defaultFileName());
        refresh();
    }

    private YearMonth chosenMonth() {
        int year = ((Number) yearSpinner.getValue()).intValue();
        return YearMonth.of(year, monthBox.getSelectedIndex() + 1);
    }

    private String defaultFileName() {
        return "report-" + username + "-" + chosenMonth() + ".csv";
    }
}
