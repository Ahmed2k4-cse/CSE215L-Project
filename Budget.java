public class Budget {

private static final String SEPARATOR = "|";

    private final String username;
    private final String category;
    private double limit;

    public Budget(String username, String category, double limit) throws InvalidAmountException {
        if (username == null || username.isBlank() || category == null || category.isBlank()) {
            throw new IllegalArgumentException("Username and category cannot be empty.");
        }
        if (username.contains(SEPARATOR) || category.contains(SEPARATOR)) {
            throw new IllegalArgumentException("Username and category cannot contain '" + SEPARATOR + "'.");
        }
        checkLimit(limit);
        this.username = username;
        this.category = category;
        this.limit = limit;
    }

    // Rejects a budget limit that is not positive and finite.
    private static void checkLimit(double limit) throws InvalidAmountException {
        if (Double.isNaN(limit) || Double.isInfinite(limit) || limit <= 0) {
            throw new InvalidAmountException("Budget limit must be a number greater than zero.");
        }
    }

public String getUsername() {
        return username;
    }

    public String getCategory() {
        return category;
    }

    public double getLimit() {
        return limit;
    }

    public void setLimit(double limit) throws InvalidAmountException {
        checkLimit(limit);
        this.limit = limit;
    }

    // Converts this budget into one saved text line.
    public String toFileString() {
        return username + SEPARATOR + category + SEPARATOR + limit;
    }

    // Builds a budget from one saved text line.
    public static Budget fromFileString(String line) {
        if (line == null) {
            throw new IllegalArgumentException("Budget line is missing.");
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Bad budget line: " + line);
        }
        try {
            return new Budget(parts[0], parts[1], Double.parseDouble(parts[2]));
        } catch (InvalidAmountException e) {
            throw new IllegalArgumentException("Bad budget line: " + line, e);
        }
    }
}
