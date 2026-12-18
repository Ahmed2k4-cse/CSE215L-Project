import java.time.format.DateTimeParseException;
import java.time.LocalDate;

public class Subscription implements Renewable {

    private static final String SEPARATOR = "|";

    private String id;
    private final String username;
    private String name;
    private double price;
    private String category;
    private BillingCycle cycle;
    private LocalDate nextDueDate;
    private boolean paid;

    public Subscription(String username, String name, double price, String category,
                        BillingCycle cycle, LocalDate nextDueDate) throws InvalidAmountException {
        this("", username, name, price, category, cycle, nextDueDate, false);
    }

    private Subscription(String id, String username, String name, double price, String category,
                         BillingCycle cycle, LocalDate nextDueDate, boolean paid) throws InvalidAmountException {
        if (id == null) {
            throw new IllegalArgumentException("Id cannot be null.");
        }
        checkText(username, "Username");
        checkText(name, "Name");
        checkText(category, "Category");
        checkPrice(price);
        checkNotNull(cycle, "Billing cycle");
        checkNotNull(nextDueDate, "Next due date");
        this.id = id;
        this.username = username;
        this.name = name;
        this.price = price;
        this.category = category;
        this.cycle = cycle;
        this.nextDueDate = nextDueDate;
        this.paid = paid;
    }

    // Checks required text and rejects the file separator.
    private static void checkText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        if (value.contains(SEPARATOR)) {
            throw new IllegalArgumentException(label + " cannot contain '" + SEPARATOR + "'.");
        }
    }

    // Rejects a missing required value.
    private static void checkNotNull(Object value, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
    }

    // Rejects a price that is not positive and finite.
    private static void checkPrice(double price) throws InvalidAmountException {
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0) {
            throw new InvalidAmountException("Price must be a number greater than zero.");
        }
    }

public String getId() {
        return id;
    }

    public void setId(String id) {
        checkText(id, "Id");
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public String getCategory() {
        return category;
    }

    public BillingCycle getCycle() {
        return cycle;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setName(String name) {
        checkText(name, "Name");
        this.name = name;
    }

    public void setPrice(double price) throws InvalidAmountException {
        checkPrice(price);
        this.price = price;
    }

    public void setCategory(String category) {
        checkText(category, "Category");
        this.category = category;
    }

    public void setCycle(BillingCycle cycle) {
        checkNotNull(cycle, "Billing cycle");
        this.cycle = cycle;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        checkNotNull(nextDueDate, "Next due date");
        this.nextDueDate = nextDueDate;
    }

    public boolean isPaid() {
        return paid;
    }

    // Marks the current billing period as paid.
    public void markPaid() {
        paid = true;
    }

    // Clears the paid flag for the next billing period.
    public void clearPaid() {
        paid = false;
    }

    // weekly x 52, monthly x 12, yearly x 1
    public double getYearlyCost() {
        return price * cycle.getTimesPerYear();
    }

    // True from today up to and including today + days. Overdue bills are not "due soon".
    @Override
    // Checks whether the due date falls within the requested range.
    public boolean isDueSoon(LocalDate today, int days) {
        if (days < 0) {
            throw new IllegalArgumentException("Days cannot be negative.");
        }
        return !nextDueDate.isBefore(today) && !nextDueDate.isAfter(today.plusDays(days));
    }

    public boolean isOverdue(LocalDate today) {
        return nextDueDate.isBefore(today);
    }

    // Moves the due date forward by one billing cycle.
    @Override
    // Moves the due date forward by one billing cycle.
    public void renew() {
        switch (cycle) {
            case WEEKLY:
                nextDueDate = nextDueDate.plusWeeks(1);
                break;
            case MONTHLY:
                nextDueDate = nextDueDate.plusMonths(1);
                break;
            case YEARLY:
                nextDueDate = nextDueDate.plusYears(1);
                break;
        }
    }

    // Converts this subscription into one saved text line.
    public String toFileString() {
        return id + SEPARATOR + username + SEPARATOR + name + SEPARATOR + price + SEPARATOR
                + category + SEPARATOR + cycle + SEPARATOR + nextDueDate + SEPARATOR + paid;
    }

    // Builds a subscription from one saved text line.
    public static Subscription fromFileString(String line) {
        if (line == null) {
            throw new IllegalArgumentException("Subscription line is missing.");
        }
        String[] p = line.split("\\|", -1);
        if (p.length != 7 && p.length != 8) {
            throw new IllegalArgumentException("Bad subscription line: " + line);
        }
        try {
            boolean paid = false;
            if (p.length == 8) {
                if (!"true".equalsIgnoreCase(p[7]) && !"false".equalsIgnoreCase(p[7])) {
                    throw new IllegalArgumentException("Bad subscription line: " + line);
                }
                paid = Boolean.parseBoolean(p[7]);
            }
            return new Subscription(p[0], p[1], p[2], Double.parseDouble(p[3]), p[4],
                    BillingCycle.valueOf(p[5]), LocalDate.parse(p[6]), paid);
        } catch (InvalidAmountException | DateTimeParseException e) {
            throw new IllegalArgumentException("Bad subscription line: " + line, e);
        }
    }
}
