import java.time.LocalDate;

public class Income extends Transaction {
    private String source;

    public Income(String username, double amount, LocalDate date, String category, String source, String note)
            throws InvalidAmountException {
        super(username, amount, date, category, note);
        this.source = source == null ? "" : source;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source == null ? "" : source;
    }

    @Override
    protected String getDetail() {
        return source;
    }

    @Override
    public String getType() {
        return "INCOME";
    }

    @Override
    public String getDescription() {
        return "Income: " + getAmount() + " from " + source + " (" + getCategory() + ")";
    }

    @Override
    public String toFileString() {
        return getType() + "|" + cleanFileField(getId()) + "|" + cleanFileField(getUsername()) + "|"
                + getAmount() + "|" + getDate() + "|" + cleanFileField(getCategory()) + "|"
                + cleanFileField(getNote()) + "|" + cleanFileField(source);
    }
}
