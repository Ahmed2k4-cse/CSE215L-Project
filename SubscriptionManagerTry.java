import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SubscriptionManagerTry {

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

    static Subscription make(String user, String name, double price, BillingCycle cycle, LocalDate due) throws Exception {
        return new Subscription(user, name, price, "Entertainment", cycle, due);
    }

    public static void main(String[] args) throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 16);
        SubscriptionManager m = new SubscriptionManager();

        Subscription netflix = make("rahim", "Netflix", 10, BillingCycle.MONTHLY, today.plusDays(3));
        Subscription gym = make("rahim", "Gym", 2, BillingCycle.WEEKLY, today.minusDays(2));
        Subscription cloud = make("rahim", "Cloud", 50, BillingCycle.YEARLY, today.plusDays(100));
        Subscription later = make("rahim", "News", 5, BillingCycle.MONTHLY, today.plusDays(7));
        Subscription tooFar = make("rahim", "Magazine", 5, BillingCycle.MONTHLY, today.plusDays(8));
        Subscription saras = make("sara", "Music", 8, BillingCycle.MONTHLY, today.plusDays(1));

        // 1. Adding
        m.add(netflix);
        m.add(gym);
        m.add(cloud);
        m.add(later);
        m.add(tooFar);
        m.add(saras);
        check("getAll has 6", m.getAll().size() == 6);
        check("rahim has 5", m.getByUser("rahim").size() == 5);
        check("sara has 1", m.getByUser("sara").size() == 1);
        check("getByUser ignores capitals", m.getByUser("RAHIM").size() == 5);
        check("nobody has 0", m.getByUser("nobody").isEmpty());

        boolean dup = false;
        try {
            m.add(netflix);
        } catch (IllegalArgumentException e) {
            dup = true;
        }
        check("adding the same id twice is rejected", dup);
        boolean nul = false;
        try {
            m.add(null);
        } catch (IllegalArgumentException e) {
            nul = true;
        }
        check("adding null is rejected", nul);
        check("still 6 after rejected adds", m.getAll().size() == 6);

        // 2. Finding
        check("findById finds it", m.findById(gym.getId()) == gym);
        check("findById missing is null", m.findById("nope") == null);

        // 3. Due soon: overdue plus next 7 days, soonest first
        List<Subscription> due = m.getDueSoon("rahim", today);
        check("due soon has 3 (gym overdue, netflix, news)", due.size() == 3);
        check("first is the overdue one", due.get(0) == gym);
        check("second is netflix", due.get(1) == netflix);
        check("third is the one due in exactly 7 days", due.get(2) == later);
        check("day 8 is not included", !due.contains(tooFar));
        check("far future is not included", !due.contains(cloud));
        check("sara's is not in rahim's list", !due.contains(saras));
        check("sara due soon has 1", m.getDueSoon("sara", today).size() == 1);
        check("nobody due soon is empty", m.getDueSoon("nobody", today).isEmpty());

        // 4. Total yearly cost
        // rahim: netflix 120 + gym 104 + cloud 50 + news 60 + magazine 60 = 394
        check("rahim yearly total 394", m.getTotalYearlyCost("rahim") == 394);
        check("sara yearly total 96", m.getTotalYearlyCost("sara") == 96);
        check("nobody yearly total 0", m.getTotalYearlyCost("nobody") == 0);

        // 5. Update
        Subscription changed = Subscription.fromFileString(netflix.toFileString());
        changed.setPrice(20);
        check("update finds it", m.update(changed));
        check("update replaced the stored one", m.findById(netflix.getId()) == changed);
        check("count unchanged after update", m.getAll().size() == 6);
        check("total reflects update (rahim 394 + 120)", m.getTotalYearlyCost("rahim") == 514);
        Subscription stranger = make("rahim", "Ghost", 1, BillingCycle.MONTHLY, today);
        check("update of an unknown id returns false", !m.update(stranger));
        check("update null returns false", !m.update(null));
        check("count still 6", m.getAll().size() == 6);

        // 6. Renewing the stored object changes what is due soon
        gym.renew();
        gym.renew();
        check("renewed gym is no longer due soon", !m.getDueSoon("rahim", today).contains(gym));

        // 7. Remove
        check("remove existing", m.remove(cloud.getId()));
        check("rahim now has 4", m.getByUser("rahim").size() == 4);
        check("remove again returns false", !m.remove(cloud.getId()));
        check("remove unknown returns false", !m.remove("nope"));

        // 8. Save and load support
        List<Subscription> copy = m.getAll();
        copy.clear();
        check("changing the copy does not change the manager", m.getAll().size() == 5);
        List<Subscription> loaded = new ArrayList<>();
        loaded.add(make("ali", "Game pass", 15, BillingCycle.MONTHLY, today));
        m.setSubscriptions(loaded);
        check("setSubscriptions replaces everything", m.getAll().size() == 1);
        check("loaded one is findable", m.getByUser("ali").size() == 1);
        check("old ones are gone", m.getByUser("rahim").isEmpty());
        loaded.clear();
        check("clearing the loaded list does not affect the manager", m.getAll().size() == 1);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}