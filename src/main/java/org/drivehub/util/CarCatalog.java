package org.drivehub.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.drivehub.exception.InvalidCarException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Каталог моделей по тарифам. Классы автомобилей не пересекаются:
 * одна модель принадлежит ровно одному тарифу.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CarCatalog {
    private static final Map<String, List<String>> MODELS_BY_TARIFF = Map.of(
            "ECONOMY", List.of("Lada Vesta", "Lada Granta", "Kia Rio", "Hyundai Solaris"),
            "COMFORT", List.of("Skoda Octavia", "Haval Jolion", "Geely Coolray", "Changan UNI-V"),
            "BUSINESS", List.of("Toyota Camry", "Kia K5", "Mazda 6", "Skoda Superb"),
            "PREMIER", List.of("BMW 5 Series", "Mercedes E-Class", "Audi A6", "Lexus ES"));

    public static List<String> modelsFor(String tariff) {
        if (tariff == null) {
            return List.of();
        }
        return MODELS_BY_TARIFF.getOrDefault(tariff.toUpperCase(), List.of());
    }

    public static Optional<String> findTariffOf(String model) {
        if (model == null) {
            return Optional.empty();
        }
        return MODELS_BY_TARIFF.entrySet().stream()
                .filter(entry -> entry.getValue().stream().anyMatch(m -> m.equalsIgnoreCase(model.trim())))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    /**
     * Модель из каталога может использоваться только со своим тарифом.
     * Неизвестные (введённые вручную) модели проверку проходят.
     */
    public static void checkModelMatchesTariff(String model, String tariff) {
        findTariffOf(model)
                .filter(modelTariff -> !modelTariff.equalsIgnoreCase(tariff))
                .ifPresent(modelTariff -> {
                    throw new InvalidCarException("Модель " + model.trim() + " относится к тарифу " + modelTariff
                            + ", а выбран тариф " + tariff + ". Выберите другую модель или тариф.");
                });
    }
}
