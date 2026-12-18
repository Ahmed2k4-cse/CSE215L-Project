import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// Creates an account or returns to the login screen.
public class RegisterScreen extends Screen implements ActionListener {

    private final AccountManager accounts;
    private final Runnable onDone;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton createButton;
    private final JButton backButton;

    public RegisterScreen(AccountManager accounts, Runnable onDone) {
        super("Register");
        this.accounts = accounts;
        this.onDone = onDone;

        setLayout(new GridLayout(6, 1));
        add(new JLabel("Create Username:"));
        usernameField = new JTextField();
        add(usernameField);
        add(new JLabel("Create Password:"));
        passwordField = new JPasswordField();
        add(passwordField);

        createButton = new JButton("Create Account");
        backButton = new JButton("Back to Login");
        add(createButton);
        add(backButton);
        createButton.addActionListener(this);
        backButton.addActionListener(this);

        refresh();
    }

    // Checks the registration fields and creates the account.
    private void onCreate() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        try {
            accounts.register(username, password);
            showMessage("Account created successfully!");
            if (onDone != null) {
                onDone.run();
            }
        } catch (InvalidInputException | DuplicateUsernameException | DataFileException e) {
            showError(e.getMessage());
        }
    }

@Override
    public void actionPerformed(ActionEvent event) {
        if (event.getSource() == createButton) {
            onCreate();
        } else if (event.getSource() == backButton && onDone != null) {
            onDone.run();
        }
    }

    @Override
    public void refresh() {
        usernameField.setText("");
        passwordField.setText("");
    }

}
