public class BudgetTry {

    static int passed = 0;
    static int failed = 0;

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. Normal budget
        Budget b = new Budget("rahim", "Food", 300);
        check("getUsername", b.getUsername().equals("rahim"));
        check("getCategory", b.getCategory().equals("Food"));
        check("getLimit", b.getLimit() == 300);

        // 2. Save to a line and load it back
        String line = b.toFileString();
        check("toFileString format", line.equals("rahim|Food|300.0"));
        Budget copy = Budget.fromFileString(line);
        check("round trip username", copy.getUsername().equals("rahim"));
        check("round trip category", copy.getCategory().equals("Food"));
        check("round trip limit", copy.getLimit() == 300);

        // 3. Bad limits in the constructor
        double[] badLimits = {0, -5, Double.NaN, Double.POSITIVE_INFINITY};
        for (double bad : badLimits) {
            boolean rejected = false;
            try {
                new Budget("rahim", "Food", bad);
            } catch (InvalidAmountException e) {
                rejected = true;
            }
            check("constructor rejects " + bad, rejected);
        }

        // 4. setLimit
        boolean rejected = false;
        try {
            b.setLimit(-1);
        } catch (InvalidAmountException e) {
            rejected = true;
        }
        check("setLimit rejects -1", rejected);
        check("limit unchanged after bad setLimit", b.getLimit() == 300);
        b.setLimit(450.5);
        check("setLimit accepts 450.5", b.getLimit() == 450.5);

        // 5. Empty or illegal names
        String[][] badNames = {{"", "Food"}, {"rahim", ""}, {" ", "Food"}, {"rahim", "Fo|od"}, {"ra|him", "Food"}};
        for (String[] n : badNames) {
            boolean bad = false;
            try {
                new Budget(n[0], n[1], 100);
            } catch (IllegalArgumentException e) {
                bad = true;
            }
            check("rejects name [" + n[0] + "] / [" + n[1] + "]", bad);
        }

        // 6. Damaged saved lines
        String[] badLines = {"a|b", "a|b|x", "a|b|0", "|b|5", "a|b|5|6", ""};
        for (String l : badLines) {
            boolean bad = false;
            try {
                Budget.fromFileString(l);
            } catch (IllegalArgumentException e) {
                bad = true;
            }
            check("fromFileString rejects \"" + l + "\"", bad);
        }
        boolean nullBad = false;
        try {
            Budget.fromFileString(null);
        } catch (IllegalArgumentException e) {
            nullBad = true;
        }
        check("fromFileString rejects null", nullBad);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}