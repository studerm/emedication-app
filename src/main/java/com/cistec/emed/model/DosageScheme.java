package com.cistec.emed.model;

import com.google.common.base.Strings;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static com.cistec.emed.model.PeriodStatus.*;

@NoArgsConstructor
@Getter
public class DosageScheme {
    LocalDate startDate;
    LocalDate endDate;
    String route; // system|code
    String patientInstruction;
    String unit; // system|code
    BigDecimal morning;
    BigDecimal noon;
    BigDecimal evening;
    BigDecimal night;

    public void setStartDate(LocalDate value) {
        if (startDate != null && !startDate.equals(value)) {
            throw new IllegalStateException("Cannot process dosages with multiple start dates");
        }
        startDate = value;
    }

    public void setEndDate(LocalDate value) {
        if (endDate != null && !endDate.equals(value)) {
            throw new IllegalStateException("Cannot process dosages with multiple end dates");
        }
        endDate = value;
    }

    public void setRoute(String system, String code) {
        // I18n lookup not working: String value = system + "|" + code;
        String value = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
        if (route != null && !route.equals(value)) {
            throw new IllegalStateException("Cannot process dosages with multiple routes");
        }
        route = value;
    }

    public void setPatientInstruction(String value) {
        if (!Strings.isNullOrEmpty(value) && patientInstruction != null && !value.equals(patientInstruction)) {
            throw new IllegalStateException("Cannot process dosages with multiple patient instructions");
        }
        patientInstruction = value;
    }

    public void setUnit(String system, String code) {
        // I18n lookup not working: String value = system + "|" + code;
        String value = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
        if (unit != null && !unit.equals(value)) {
            throw new IllegalStateException("Cannot process dosages with multiple units");
        }
        unit = value;
    }

    public void setMorning(BigDecimal value) {
        if (morning != null) {
            throw new IllegalStateException("Cannot process multiple dosages for MORNING");
        }
        morning = value;
    }

    public BigDecimal getMorningOrZero() {
        return morning != null ? morning : BigDecimal.ZERO;
    }

    public void setNoon(BigDecimal value) {
        if (noon != null) {
            throw new IllegalStateException("Cannot process multiple dosages for NOON");
        }
        noon = value;
    }

    public BigDecimal getNoonOrZero() {
        return noon != null ? noon : BigDecimal.ZERO;
    }

    public void setEvening(BigDecimal value) {
        if (evening != null) {
            throw new IllegalStateException("Cannot process multiple dosages for EVENING");
        }
        evening = value;
    }

    public BigDecimal getEveningOrZero() {
        return evening != null ? evening : BigDecimal.ZERO;
    }

    public void setNight(BigDecimal value) {
        if (night != null) {
            throw new IllegalStateException("Cannot process multiple dosages for NIGHT");
        }
        night = value;
    }

    public BigDecimal getNightOrZero() {
        return night != null ? night : BigDecimal.ZERO;
    }

    public PeriodStatus getPeriodStatus() {
        if (endDate != null && endDate.isBefore(LocalDate.now())) {
            return EXPIRED;
        } else if (startDate != null && startDate.isAfter(LocalDate.now())) {
            return PLANNED;
        }
        return VALID;
    }
}
