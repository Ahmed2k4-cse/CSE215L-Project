import java.util.ArrayList;
import java.util.List;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class AccountManager {

    private ArrayList<User> users;
    private User currentUser;
    private FileStorage storage;

    // Constructor
    public AccountManager(FileStorage storage)
            throws DataFileException {

        this.storage = storage;
        users = new ArrayList<>();
        currentUser = null;

        loadUsers();
    }

    // Register a new account
    public User register(String user, String password)
            throws InvalidInputException,
                   DuplicateUsernameException,
                   DataFileException {

        validate(user, password);

        if (isUsernameTaken(user)) {
            throw new DuplicateUsernameException(
                    "Username is already taken.");
        }

        User newUser = new User(user, hash(password));

        users.add(newUser);

        try {
            saveUsers();
        } catch (DataFileException e) {
            // The account was not saved, so do not keep it in memory either
            users.remove(newUser);
            throw e;
        }

        return newUser;
    }

    // Login
    public User login(String user, String password)
            throws LoginFailedException {

        if (user == null || password == null) {
            throw new LoginFailedException(
                    "Wrong username or password.");
        }

        String enteredHash = hash(password);

        for (int i = 0; i < users.size(); i++) {

            User account = users.get(i);

            if (account.getUsername().equalsIgnoreCase(user)
                    && account.getPasswordHash().equals(enteredHash)) {

                currentUser = account;

                return account;
            }
        }

        throw new LoginFailedException(
                "Wrong username or password.");
    }

    // Logout
    public void logout() {
        currentUser = null;
    }

    // Get current user
    public User getCurrentUser() {
        return currentUser;
    }

    // Check duplicate username
    public boolean isUsernameTaken(String user) {

        for (User account : users) {

            if (account.getUsername().equalsIgnoreCase(user)) {
                return true;
            }
        }

        return false;
    }

    // Validate username and password
    private void validate(String user, String password)
            throws InvalidInputException {

        if (user == null || password == null) {
            throw new InvalidInputException(
                    "Username and password cannot be empty.");
        }

        if (user.trim().isEmpty()) {
            throw new InvalidInputException(
                    "Username cannot be empty.");
        }

        if (user.length() < 4 || user.length() > 20) {
            throw new InvalidInputException(
                    "Username must be 4 to 20 characters.");
        }

        if (user.matches(".*\\s.*")) {
            throw new InvalidInputException(
                    "Username cannot contain spaces.");
        }

        // The accounts file uses | to separate the username from the password hash
        if (user.contains("|")) {
            throw new InvalidInputException(
                    "Username cannot contain the | character.");
        }

        if (password.length() < 8) {
            throw new InvalidInputException(
                    "Password must contain at least 8 characters.");
        }
    }

    // Convert password into SHA-256 hash
    private String hash(String password) {

        try {

            MessageDigest md =
                    MessageDigest.getInstance("SHA-256");

            byte[] result = md.digest(password.getBytes());

            StringBuilder hex = new StringBuilder();

            for (byte b : result) {

                String value = Integer.toHexString(b & 0xff);

                if (value.length() == 1) {
                    hex.append("0");
                }

                hex.append(value);
            }

            return hex.toString();

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 is not available.");
        }
    }

    // Load saved accounts
    public void loadUsers() throws DataFileException {

        ArrayList<User> loaded = new ArrayList<>();

        List<String> lines =
                storage.readLines("accounts.txt");

        for (String line : lines) {

            if (line.isBlank()) {
                continue;
            }

            try {

                User account = User.fromFileString(line);

                loaded.add(account);

            } catch (IllegalArgumentException e) {

                throw new DataFileException(
                        "Account file contains invalid data.");
            }
        }

        users = loaded;
    }

    // Save accounts
    private void saveUsers() throws DataFileException {

        ArrayList<String> lines = new ArrayList<>();

        for (User account : users) {

            lines.add(account.toFileString());
        }

        storage.writeLines("accounts.txt", lines);
    }
}

