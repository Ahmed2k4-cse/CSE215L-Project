import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.JButton;
import javax.swing.JLabel;
import java.awt.GridLayout;//Arranges components
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class RegisterScreen extends Screen implements ActionListener {

    private AccountManager accounts;//Communicates with AccountManager
    private Runnable onDone;//Stores the action to perform after registration.Because RegisterScreen needs AccountManager to create new accounts and needs an action to perform after successful registration.
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton createButton;
    private JButton backButton;

    // Constructor
    public RegisterScreen(AccountManager accounts, Runnable onDone) {

        super("Register");

        this.accounts = accounts;//this refers to the current object.
        this.onDone = onDone;

        setLayout(new GridLayout(6, 1));//- 6 rows.1 column.

        add(new JLabel("Create Username:"));
        usernameField = new JTextField();
        add(usernameField);
        add(new JLabel("Create Password:"));

        passwordField = new JPasswordField();//JPasswordField instead of JTextField Because JPasswordField masks the password characters while the user types.
        add(passwordField);

        createButton = new JButton("Create Account");
        add(createButton);

        backButton = new JButton("Back to Login");
        add(backButton);

        createButton.addActionListener(this);
        backButton.addActionListener(this);//When the Create Account button is clicked, send the event to this RegisterScreen object

        refresh();
    }

    // Handle button click
    @Override
    public void actionPerformed(ActionEvent e) {

        if (e.getSource() == createButton) {
            onCreate();
        } else if (e.getSource() == backButton) {
            // Go back to the login screen without creating an account
            if (onDone != null) {
                onDone.run();
            }
        }
    }

    // Clear the input fields
    @Override
    public void refresh() {

        usernameField.setText("");//Clears the username.
        passwordField.setText("");//Clears the password.Remember: "" represents an empty String.
    }

    // Register a new user
    private void onCreate() {//It performs the actual account registration

        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        try {

            accounts.register(username, password);

            showMessage("Account created successfully!");

            if (onDone != null) {
                onDone.run();//This checks whether an action was provided.If an action exists, .run() executes it
            }

        } catch (InvalidInputException e) {
            showError(e.getMessage());
        } catch (DuplicateUsernameException e) {
            showError(e.getMessage());
        } catch (DataFileException e) {
            showError(e.getMessage());
        }
    }
}
