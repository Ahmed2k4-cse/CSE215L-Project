public class User {
    private final String username;
    private final String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    // Converts this user into one saved text line.
    public String toFileString() {
        return username + "|" + password;
    }

    // Builds a user from one saved text line.
    public static User fromFileString(String line) {
        String[] parts = line.split("\\|");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid data");
        }
        return new User(parts[0], parts[1]);
    }
}
