import java.time.LocalDate;

public class Expense extends Transaction {
    private String paymentMethod;

    public Expense(String username, double amount, LocalDate date, String category,
                   String paymentMethod, String note) throws InvalidAmountException {
        super(username, amount, date, category, note);
        this.paymentMethod = paymentMethod == null ? "" : paymentMethod;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String method) {
        this.paymentMethod = method == null ? "" : method;
    }

    @Override
    protected String getDetail() {
        return paymentMethod;
    }

    @Override
    public String getType() {
        return "EXPENSE";
    }

    @Override
    public String getDescription() {
        return "Expense: " + getAmount() + " paid by " + paymentMethod + " (" + getCategory() + ")";
    }

    @Override
    public String toFileString() {
        return getType() + "|" + cleanFileField(getId()) + "|" + cleanFileField(getUsername()) + "|"
                + getAmount() + "|" + getDate() + "|" + cleanFileField(getCategory()) + "|"
                + cleanFileField(getNote()) + "|" + cleanFileField(paymentMethod);
    }
}
