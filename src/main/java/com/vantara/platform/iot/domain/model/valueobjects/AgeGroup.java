package com.vantara.platform.iot.domain.model.valueobjects;

import java.time.LocalDate;

/**
 * Age group that selects the vital thresholds. Same rule as livestock and the web app: an animal is a calf while it
 * is younger than six calendar months.
 */
public enum AgeGroup {
    ADULT,
    CALF;

    /**
     * @param birthDate birth date of the animal, or {@code null} when unknown (treated as adult)
     * @param today     reference date
     * @return {@link #CALF} when {@code today} is strictly before the six-month birthday
     */
    public static AgeGroup of(LocalDate birthDate, LocalDate today) {
        if (birthDate == null || birthDate.isAfter(today)) {
            return ADULT;
        }
        return today.isBefore(birthDate.plusMonths(6)) ? CALF : ADULT;
    }
}
