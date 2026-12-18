public enum BillingCycle {
    WEEKLY(52),
    MONTHLY(12),
    YEARLY(1);

    private final int timesPerYear;

    BillingCycle(int timesPerYear) {
        this.timesPerYear = timesPerYear;
    }

    public int getTimesPerYear() {
        return timesPerYear;
    }
}
