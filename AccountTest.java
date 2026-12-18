public class AccountTest {
  

    public static void main(String[] args) {

        try {

            // Create FileStorage object
            FileStorage storage = new FileStorage("data");

            // Create AccountManager object
            AccountManager manager = new AccountManager(storage);

            System.out.println("ACCOUNT TEST STARTED");

            // Test 1: Register a new account
            System.out.println("\nTest 1: Register account");
if (!manager.isUsernameTaken("zara46")) {
            User user = manager.register("zara46", "abcd1234");

            System.out.println("Account created: "
                    + user.getUsername());
 } else {
                System.out.println("Account already exists.");
            }

            //  2: Check duplicate username
            System.out.println("\nTest 2: Duplicate username");

            try {

                manager.register("zara46", "password170");
                System.out.println("Duplicate test failed.");

            } catch (DuplicateUsernameException e) {

                System.out.println("Duplicate username detected.");
            }

            //  3: Test incorrect password
            System.out.println("\nTest 3: Wrong password");

            try {

                manager.login("zara46", "1234abcd");
                System.out.println("Wrong password test failed.");

            } catch (LoginFailedException e) {

                System.out.println("Wrong password. Login failed." );
            }

            // Test 4: Login with correct password
            System.out.println("\nTest 4: Correct login");

             manager.login("zara46", "abcd1234");

            System.out.println("Login successful. Current user: "
                    + manager.getCurrentUser().getUsername());

            // Test 5: Logout
            System.out.println("\nTest 5: Logout");

            manager.logout();

            if (manager.getCurrentUser() == null) {
                System.out.println("Logout successful.");
            } else {
                System.out.println("Logout unsuccessful.");
            }

            // Test 6: Load saved accounts again
            System.out.println("\nTest 6: Reload saved accounts");

            AccountManager manager2 = new AccountManager(storage);

            User loggedInAgain =
                    manager2.login("zara46", "abcd1234");

            System.out.println("Saved account loadedand login successful "
                    + loggedInAgain.getUsername());

            System.out.println("\nALL TESTS COMPLETED.");

        } catch (InvalidInputException
                | DuplicateUsernameException
                | LoginFailedException
                | DataFileException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
  

//when testing AccountTest, remember that registering alex123 again will fail if that username is already saved from an earlier test. Use a fresh test username when needed.