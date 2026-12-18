import java.time.LocalDate;
import java.util.UUID;

public abstract class Transaction implements Exportable {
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
        this.id = UUID.randomUUID().toString();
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

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be empty.");
        }
        this.date = date;
    }

    public void setCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        this.category = category;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public abstract String getType();

    // The source of an income or the payment method of an expense (children override this)
    protected String getDetail() {
        return "";
    }

    // First line of a CSV report, matching toCsvRow()
    public static String csvHeader() {
        return "id,username,amount,date,category,note,type,detail";
    }

    public abstract String getDescription();

    public abstract String toFileString();

    protected String cleanFileField(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\n", " ").replace("\r", " ");
    }

    protected String csv(String value) {
        if (value == null) {
            value = "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String toCsvRow() {
        return csv(id) + "," + csv(username) + "," + amount + "," + date + ","
                + csv(category) + "," + csv(note) + "," + getType() + "," + csv(getDetail());
    }
}
