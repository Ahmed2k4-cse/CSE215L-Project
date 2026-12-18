import java.time.LocalDate;

public abstract class Transaction {
    private String id;
    private String username;
    private double amount;
    private LocalDate date;
    private String category;
    private String note;

    protected Transaction(String username, double amount, LocalDate date, String category, String note)
            throws InvalidAmountException {
        setAmount(amount);
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be empty.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        // The manager assigns the next serial number when this is added.
        this.id = "";
        this.username = username;
        this.date = date;
        this.category = category;
        this.note = note;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getCategory() {
        return category;
    }

    public String getNote() {
        return note;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setAmount(double amount) throws InvalidAmountException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be a number greater than zero.");
        }
        this.amount = amount;
    }

    public abstract String getType();

    public abstract String toFileString();

    // Replaces characters that would break the saved line format.
    protected String cleanFileField(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\n", " ").replace("\r", " ");
    }

}
