import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SubscriptionManager {
    // A subscription counts as "due soon" if it falls within this many days (overdue ones are included too).
    public static final int DUE_SOON_DAYS = 7;

    private final ArrayList<Subscription> subscriptions = new ArrayList<>();

    public void add(Subscription s) {
        if (s == null) {
            throw new IllegalArgumentException("Subscription is required.");
        }
        if (findById(s.getId()) != null) {
            throw new IllegalArgumentException("A subscription with this id already exists.");
        }
        subscriptions.add(s);
    }

    // Replaces the stored subscription that has the same id. Returns false if there is none.
    public boolean update(Subscription s) {
        if (s == null) {
            return false;
        }
        for (int i = 0; i < subscriptions.size(); i++) {
            if (subscriptions.get(i).getId().equals(s.getId())) {
                subscriptions.set(i, s);
                return true;
            }
        }
        return false;
    }

    public boolean remove(String id) {
        Subscription existing = findById(id);
        if (existing == null) {
            return false;
        }
        subscriptions.remove(existing);
        return true;
    }

    public Subscription findById(String id) {
        for (Subscription s : subscriptions) {
            if (s.getId().equals(id)) {
                return s;
            }
        }
        return null;
    }

    public List<Subscription> getByUser(String user) {
        List<Subscription> result = new ArrayList<>();
        for (Subscription s : subscriptions) {
            if (s.getUsername().equalsIgnoreCase(user)) {
                result.add(s);
            }
        }
        return result;
    }

    // Advances bills that were paid early once their due date has passed.
    public boolean advancePaidSubscriptions(String user, LocalDate today) {
        if (today == null) {
            throw new IllegalArgumentException("Today is required.");
        }
        boolean changed = false;
        for (Subscription s : getByUser(user)) {
            if (s.isPaid() && s.getNextDueDate().isBefore(today)) {
                s.renew();
                s.clearPaid();
                changed = true;
            }
        }
        return changed;
    }

    // Overdue and due within DUE_SOON_DAYS, soonest first. Paid bills are excluded.
    public List<Subscription> getDueSoon(String user, LocalDate today) {
        advancePaidSubscriptions(user, today);
        List<Subscription> result = new ArrayList<>();
        for (Subscription s : getByUser(user)) {
            if (!s.isPaid() && (s.isOverdue(today) || s.isDueSoon(today, DUE_SOON_DAYS))) {
                result.add(s);
            }
        }
        result.sort(Comparator.comparing(Subscription::getNextDueDate));
        return result;
    }

    public double getTotalYearlyCost(String user) {
        double total = 0;
        for (Subscription s : getByUser(user)) {
            total += s.getYearlyCost();
        }
        return total;
    }

    // Used when saving and loading.
    public List<Subscription> getAll() {
        return new ArrayList<>(subscriptions);
    }

    public void setSubscriptions(List<Subscription> list) {
        subscriptions.clear();
        subscriptions.addAll(list);
    }
}
