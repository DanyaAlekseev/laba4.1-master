package org.drivehub.util;

import org.drivehub.exception.InvalidCarException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CarCatalogTest {
    private static final List<String> TARIFFS = List.of("ECONOMY", "COMFORT", "BUSINESS", "PREMIER");

    @Test
    @DisplayName("Модели разных тарифов не пересекаются")
    void shouldNotShareModelsBetweenTariffs() {
        Set<String> seen = new HashSet<>();
        for (String tariff : TARIFFS) {
            assertFalse(CarCatalog.modelsFor(tariff).isEmpty());
            for (String model : CarCatalog.modelsFor(tariff)) {
                assertEquals(true, seen.add(model.toLowerCase()), "Модель повторяется: " + model);
            }
        }
    }

    @Test
    @DisplayName("Kia Rio относится к ECONOMY и не подходит для PREMIER")
    void shouldRejectModelFromAnotherClass() {
        assertEquals("ECONOMY", CarCatalog.findTariffOf("kia rio").orElseThrow());
        assertThrows(InvalidCarException.class, () -> CarCatalog.checkModelMatchesTariff("Kia Rio", "PREMIER"));
    }

    @Test
    @DisplayName("Своя модель и модель своего класса проверку проходят")
    void shouldAcceptOwnAndUnknownModels() {
        assertDoesNotThrow(() -> CarCatalog.checkModelMatchesTariff("BMW 5 Series", "PREMIER"));
        assertDoesNotThrow(() -> CarCatalog.checkModelMatchesTariff("Моя редкая модель", "PREMIER"));
    }
}
