package org.drivehub.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import org.drivehub.exception.InvalidCarException;

@Getter
@ToString
public class Insurance {
    private final String name;
    private double pricePerDay;

    @Builder
    public Insurance(String name, double pricePerDay) {
        this.name = name;
        setPricePerDay(pricePerDay);
    }

    public void setPricePerDay(double pricePerDay) {
        if (pricePerDay < 0) {
            throw new InvalidCarException("Стоимость страховки не может быть отрицательной! Передано: " + pricePerDay);
        }
        this.pricePerDay = pricePerDay;
    }
}
