import java.time.LocalDate;

public class SubscriptionTry {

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

    static Subscription make(double price, BillingCycle cycle, LocalDate due) throws Exception {
        return new Subscription("rahim", "Netflix", price, "Entertainment", cycle, due);
    }

    public static void main(String[] args) throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 16);

        // 1. Basic getters
        Subscription s = make(10, BillingCycle.MONTHLY, LocalDate.of(2026, 12, 25));
        check("getUsername", s.getUsername().equals("rahim"));
        check("getName", s.getName().equals("Netflix"));
        check("getPrice", s.getPrice() == 10);
        check("getCategory", s.getCategory().equals("Entertainment"));
        check("getCycle", s.getCycle() == BillingCycle.MONTHLY);
        check("getNextDueDate", s.getNextDueDate().equals(LocalDate.of(2026, 12, 25)));
        check("id is not empty", !s.getId().isEmpty());
        check("two subscriptions get different ids", !s.getId().equals(make(10, BillingCycle.MONTHLY, today).getId()));

        // 2. Yearly cost
        check("monthly 10 -> 120", make(10, BillingCycle.MONTHLY, today).getYearlyCost() == 120);
        check("weekly 2 -> 104", make(2, BillingCycle.WEEKLY, today).getYearlyCost() == 104);
        check("yearly 50 -> 50", make(50, BillingCycle.YEARLY, today).getYearlyCost() == 50);

        // 3. Due soon (today is 2026-12-16, window 7 days)
        check("due today is due soon", make(5, BillingCycle.MONTHLY, today).isDueSoon(today, 7));
        check("due in 7 days is due soon", make(5, BillingCycle.MONTHLY, today.plusDays(7)).isDueSoon(today, 7));
        check("due in 8 days is NOT due soon", !make(5, BillingCycle.MONTHLY, today.plusDays(8)).isDueSoon(today, 7));
        check("due yesterday is NOT due soon", !make(5, BillingCycle.MONTHLY, today.minusDays(1)).isDueSoon(today, 7));
        check("days=0 and due today", make(5, BillingCycle.MONTHLY, today).isDueSoon(today, 0));
        check("days=0 and due tomorrow", !make(5, BillingCycle.MONTHLY, today.plusDays(1)).isDueSoon(today, 0));
        boolean rejected = false;
        try {
            s.isDueSoon(today, -1);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check("negative days rejected", rejected);

        // 4. Overdue
        check("yesterday is overdue", make(5, BillingCycle.MONTHLY, today.minusDays(1)).isOverdue(today));
        check("today is not overdue", !make(5, BillingCycle.MONTHLY, today).isOverdue(today));
        check("tomorrow is not overdue", !make(5, BillingCycle.MONTHLY, today.plusDays(1)).isOverdue(today));

        // 5. Renewing
        Subscription w = make(2, BillingCycle.WEEKLY, LocalDate.of(2026, 12, 16));
        w.renew();
        check("weekly renew", w.getNextDueDate().equals(LocalDate.of(2026, 12, 23)));
        Subscription m = make(10, BillingCycle.MONTHLY, LocalDate.of(2026, 12, 15));
        m.renew();
        check("monthly renew across new year", m.getNextDueDate().equals(LocalDate.of(2027, 1, 15)));
        Subscription y = make(50, BillingCycle.YEARLY, LocalDate.of(2026, 12, 16));
        y.renew();
        check("yearly renew", y.getNextDueDate().equals(LocalDate.of(2027, 12, 16)));
        Subscription jan31 = make(10, BillingCycle.MONTHLY, LocalDate.of(2027, 1, 31));
        jan31.renew();
        check("31 Jan monthly -> 28 Feb", jan31.getNextDueDate().equals(LocalDate.of(2027, 2, 28)));
        Subscription leap = make(50, BillingCycle.YEARLY, LocalDate.of(2028, 2, 29));
        leap.renew();
        check("29 Feb yearly -> 28 Feb", leap.getNextDueDate().equals(LocalDate.of(2029, 2, 28)));
        Subscription twice = make(10, BillingCycle.MONTHLY, LocalDate.of(2026, 12, 15));
        twice.renew();
        twice.renew();
        check("two renewals", twice.getNextDueDate().equals(LocalDate.of(2027, 2, 15)));

        // 6. Works through the Renewable interface
        Renewable r = make(5, BillingCycle.WEEKLY, today);
        check("interface isDueSoon", r.isDueSoon(today, 3));
        r.renew();
        check("interface renew moved the date", !r.isDueSoon(today, 3));

        // 7. Bad prices
        double[] badPrices = {0, -1, Double.NaN, Double.POSITIVE_INFINITY};
        for (double bad : badPrices) {
            boolean ok = false;
            try {
                make(bad, BillingCycle.MONTHLY, today);
            } catch (InvalidAmountException e) {
                ok = true;
            }
            check("constructor rejects price " + bad, ok);
        }
        boolean priceRejected = false;
        try {
            s.setPrice(-3);
        } catch (InvalidAmountException e) {
            priceRejected = true;
        }
        check("setPrice rejects -3", priceRejected);
        check("price unchanged after bad setPrice", s.getPrice() == 10);
        s.setPrice(12.5);
        check("setPrice accepts 12.5", s.getPrice() == 12.5);

        // 8. Other setters
        s.setName("Spotify");
        s.setCategory("Music");
        s.setCycle(BillingCycle.YEARLY);
        s.setNextDueDate(LocalDate.of(2027, 5, 1));
        check("setters work", s.getName().equals("Spotify") && s.getCategory().equals("Music")
                && s.getCycle() == BillingCycle.YEARLY && s.getNextDueDate().equals(LocalDate.of(2027, 5, 1)));
        boolean nameRejected = false;
        try {
            s.setName(" ");
        } catch (IllegalArgumentException e) {
            nameRejected = true;
        }
        check("setName rejects blank", nameRejected);
        check("name unchanged after bad setName", s.getName().equals("Spotify"));

        // 9. Illegal text and nulls in the constructor
        Object[][] badArgs = {
            {"", "Netflix", "Ent", BillingCycle.MONTHLY, today},
            {"rahim", "", "Ent", BillingCycle.MONTHLY, today},
            {"rahim", "Net|flix", "Ent", BillingCycle.MONTHLY, today},
            {"rahim", "Netflix", "En|t", BillingCycle.MONTHLY, today},
            {"rahim", "Netflix", "", BillingCycle.MONTHLY, today},
            {"rahim", "Netflix", "Ent", null, today},
            {"rahim", "Netflix", "Ent", BillingCycle.MONTHLY, null}
        };
        for (int i = 0; i < badArgs.length; i++) {
            Object[] a = badArgs[i];
            boolean bad = false;
            try {
                new Subscription((String) a[0], (String) a[1], 5, (String) a[2], (BillingCycle) a[3], (LocalDate) a[4]);
            } catch (IllegalArgumentException e) {
                bad = true;
            }
            check("constructor rejects bad argument set " + (i + 1), bad);
        }

        // 10. Save and load
        Subscription orig = make(9.99, BillingCycle.WEEKLY, LocalDate.of(2026, 12, 20));
        Subscription loaded = Subscription.fromFileString(orig.toFileString());
        check("round trip id", loaded.getId().equals(orig.getId()));
        check("round trip username", loaded.getUsername().equals("rahim"));
        check("round trip name", loaded.getName().equals("Netflix"));
        check("round trip price", loaded.getPrice() == 9.99);
        check("round trip category", loaded.getCategory().equals("Entertainment"));
        check("round trip cycle", loaded.getCycle() == BillingCycle.WEEKLY);
        check("round trip date", loaded.getNextDueDate().equals(LocalDate.of(2026, 12, 20)));
        orig.renew();
        check("renewed date survives save and load",
                Subscription.fromFileString(orig.toFileString()).getNextDueDate().equals(LocalDate.of(2026, 12, 27)));

        // 11. Damaged lines
        String good = orig.toFileString();
        String[] badLines = {
            "", "a|b|c", good + "|extra",
            "id|rahim|Netflix|abc|Ent|MONTHLY|2026-12-20",
            "id|rahim|Netflix|0|Ent|MONTHLY|2026-12-20",
            "id|rahim|Netflix|5|Ent|DAILY|2026-12-20",
            "id|rahim|Netflix|5|Ent|MONTHLY|not-a-date",
            "id|rahim|Netflix|5|Ent|MONTHLY|2026-13-45",
            "|rahim|Netflix|5|Ent|MONTHLY|2026-12-20"
        };
        for (String l : badLines) {
            boolean bad = false;
            try {
                Subscription.fromFileString(l);
            } catch (IllegalArgumentException e) {
                bad = true;
            }
            check("fromFileString rejects \"" + l + "\"", bad);
        }
        boolean nullBad = false;
        try {
            Subscription.fromFileString(null);
        } catch (IllegalArgumentException e) {
            nullBad = true;
        }
        check("fromFileString rejects null", nullBad);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}