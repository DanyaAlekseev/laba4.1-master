package org.drivehub.billing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.drivehub.exception.DuplicateRentalException;
import org.drivehub.exception.InsufficientFundsException;
import org.drivehub.exception.InvalidEmailException;
import org.drivehub.exception.InvalidPhoneException;
import org.drivehub.exception.RentalNotFoundException;
import org.drivehub.model.Car;
import org.drivehub.repository.RentalRepository;
import org.drivehub.service.NotificationService;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class RentalManager {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+7|8)\\d{10}$");

    private static final String VIP_TARIFF = "PREMIER";

    private final NotificationService notificationService;
    private final RentalRepository repository;

    @Getter
    private int paidOrdersCount;
    @Getter
    private double paidRevenue;

    public void registerRental(String email, Car car) throws DuplicateRentalException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный Email: " + email);
        }
        if (car == null) {
            throw new IllegalArgumentException("Нельзя зарегистрировать аренду без машины (null)!");
        }
        if (car.getPhone() == null || !PHONE_PATTERN.matcher(car.getPhone()).matches()) {
            throw new InvalidPhoneException("Некорректный телефон: " + car.getPhone()
                    + " (ожидается +7XXXXXXXXXX или 8XXXXXXXXXX)");
        }
        if (repository.existsByEmail(email)) {
            throw new DuplicateRentalException("Клиент с email " + email + " уже зарегистрирован!");
        }
        repository.save(email, car);
    }

    public double processRentalByEmail(String email, int days) throws RentalNotFoundException, InsufficientFundsException {
        Car car = repository.findByEmail(email)
                .orElseThrow(() -> new RentalNotFoundException(
                        "Клиент с email " + email + " не зарегистрирован в системе проката!"));

        double finalPrice = car.calculateBillingPrice(days);
        car.withdraw(finalPrice);
        repository.savePayment(email, car.getClientBalance(), days);

        paidRevenue += finalPrice;
        paidOrdersCount++;

        String insurances = car.getAppliedInsurances().stream()
                .map(i -> String.format(" Страховка: %s (%.2f руб. в день).", i.getName(), i.getPricePerDay()))
                .collect(Collectors.joining());
        String message = String.format(
                "Аренда оплачена. Клиент: %s. Машина: %s. Тариф: %s. Дней: %d. К оплате: %.2f руб.",
                car.getClientName(), car.getModel(), car.getTariff(), days, finalPrice) + insurances;
        notificationService.sendNotification(message, email);
        return finalPrice;
    }

    public int getRentalCount() {
        return repository.count();
    }

    public List<Car> findAllRentals() {
        return repository.findAll();
    }

    public List<Car> findVipClients(double minAmount, int days) {
        return repository.findAll().stream()
                .filter(car -> car.calculateBillingPrice(days) > minAmount)
                .toList();
    }

    public List<Car> findPremierVipClients(double minAmount, int days) {
        return repository.findAll().stream()
                .filter(car -> VIP_TARIFF.equalsIgnoreCase(car.getTariff()))
                .filter(car -> car.calculateBillingPrice(days) >= minAmount)
                .toList();
    }

    public double calculateTotalRevenue(int days) {
        double total = repository.findAll().stream()
                .mapToDouble(car -> car.calculateBillingPrice(days))
                .sum();
        return Math.round(total * 100.0) / 100.0;
    }

    public long countByTariff(String tariff) {
        return repository.findAll().stream()
                .map(Car::getTariff)
                .filter(t -> t.equalsIgnoreCase(tariff))
                .count();
    }

    public Map<String, List<Car>> groupByTariff() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(Car::getTariff));
    }

    public Map<String, Long> countsByTariff() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(Car::getTariff, TreeMap::new, Collectors.counting()));
    }
}
