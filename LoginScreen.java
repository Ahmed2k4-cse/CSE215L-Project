import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// Lets the user sign in or open the registration screen.
public class LoginScreen extends Screen implements ActionListener {

    private final AccountManager accounts;
    private final Runnable onSuccess;
    private final Runnable onRegister;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JButton registerButton;

    public LoginScreen(AccountManager accounts, Runnable onSuccess, Runnable onRegister) {
        super("Login");
        this.accounts = accounts;
        this.onSuccess = onSuccess;
        this.onRegister = onRegister;

        setLayout(new GridLayout(6, 1));
        add(new JLabel("Username:"));
        usernameField = new JTextField();
        add(usernameField);
        add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        add(passwordField);

        loginButton = new JButton("Login");
        registerButton = new JButton("Register");
        add(loginButton);
        add(registerButton);
        loginButton.addActionListener(this);
        registerButton.addActionListener(this);

        refresh();
    }

    // Checks the entered credentials and handles the login result.
    private void onLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        try {
            accounts.login(username, password);
            if (onSuccess != null) {
                onSuccess.run();
            }
        } catch (LoginFailedException e) {
            showError("Incorrect username or password.");
        }
    }

@Override
    public void actionPerformed(ActionEvent event) {
        if (event.getSource() == loginButton) {
            onLogin();
        } else if (event.getSource() == registerButton && onRegister != null) {
            onRegister.run();
        }
    }

    @Override
    public void refresh() {
        usernameField.setText("");
        passwordField.setText("");
    }

}
