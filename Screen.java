import javax.swing.JOptionPane;
import javax.swing.JPanel;

// Common base for screens that refresh and show their own messages.
public abstract class Screen extends JPanel {
    private final String title;

    protected Screen(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public abstract void refresh();

    protected void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                title,
                JOptionPane.ERROR_MESSAGE
        );
    }

    protected void showMessage(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                title,
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}
