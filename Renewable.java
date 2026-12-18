import java.time.LocalDate;

public interface Renewable {
    boolean isDueSoon(LocalDate today, int days);

    void renew();
}
