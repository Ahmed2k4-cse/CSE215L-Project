import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SubscriptionManager {

public static final int DUE_SOON_DAYS = 7;

    private final ArrayList<Subscription> subscriptions = new ArrayList<>();
    private int nextSerialNumber = 1;

    // Moves the next ID past a saved numeric ID.
    private void updateNextSerialNumber(String id) {
        try {
            int number = Integer.parseInt(id);
            if (number >= nextSerialNumber && number < Integer.MAX_VALUE) {
                nextSerialNumber = number + 1;
            }
        } catch (NumberFormatException e) {
            
        }
    }

    // Assigns an ID if needed, then stores the subscription.
    public void add(Subscription s) {
        if (s == null) {
            throw new IllegalArgumentException("Subscription is required.");
        }
        if (s.getId() == null || s.getId().isBlank()) {
            while (findById(String.valueOf(nextSerialNumber)) != null) {
                nextSerialNumber++;
            }
            s.setId(String.valueOf(nextSerialNumber));
        }
        if (findById(s.getId()) != null) {
            throw new IllegalArgumentException("A subscription with this id already exists.");
        }
        subscriptions.add(s);
        updateNextSerialNumber(s.getId());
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

    // Removes the subscription with the given ID.
    public boolean remove(String id) {
        Subscription existing = findById(id);
        if (existing == null) {
            return false;
        }
        subscriptions.remove(existing);
        return true;
    }

    // Finds a subscription by its ID.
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

    // Replaces subscriptions and restores the next ID.
    public void setSubscriptions(List<Subscription> list) {
        subscriptions.clear();
        if (list != null) {
            subscriptions.addAll(list);
        }
        nextSerialNumber = 1;
        for (Subscription s : subscriptions) {
            if (s != null) {
                updateNextSerialNumber(s.getId());
            }
        }
    }

}
