import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.JButton;
import javax.swing.JLabel;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LoginScreen extends Screen implements ActionListener {

    private AccountManager accounts;
    private Runnable onSuccess;//This stores an action that should happen after successful login.
    private Runnable onRegister;//Runnable callbacks to communicate with the main window without depending directly on it.This stores an action for when the user clicks Register.

    private JTextField usernameField;// creates a box where users can type text
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton registerButton;//creates clickable buttons = JButton

    // Constructor
    public LoginScreen(AccountManager accounts,
                       Runnable onSuccess,
                       Runnable onRegister) {

        super("Login");

        this.accounts = accounts;
        this.onSuccess = onSuccess;
        this.onRegister = onRegister;

        setLayout(new GridLayout(6, 1));

        add(new JLabel("Username:"));//Displays text such as Username and Password.
        usernameField = new JTextField();
        add(usernameField);

        add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        add(passwordField);

        loginButton = new JButton("Login");
        add(loginButton);

        registerButton = new JButton("Register");
        add(registerButton);

        loginButton.addActionListener(this);
        registerButton.addActionListener(this);//Listens for button-click events.

        refresh();
    }

    // Runs when either button is clicked
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == loginButton) {
            onLogin();
        } else if (e.getSource()==registerButton) {
            if (onRegister != null) {
                onRegister.run();
            }
        }
    }

    // Clear the input fields
    @Override
    public void refresh() {
        usernameField.setText("");
        passwordField.setText("");
    }

    // Check login information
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
}