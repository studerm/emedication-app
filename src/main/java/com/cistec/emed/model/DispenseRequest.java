package com.cistec.emed.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@NoArgsConstructor
@Getter
@Setter
public class DispenseRequest {
    LocalDate startDate;
    LocalDate endDate;
    BigDecimal quantityCount;
    String quantityUnit;
    int repeatsCount;
    String substitution;

    public void setQuantityUnit(String system, String code) {
        this.quantityUnit = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getQuantityUnitOrDefault() {
        return quantityUnit != null ? quantityUnit : "quantity-undefined";
    }

    public void setSubstitution(String system, String code) {
        this.substitution = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getSubstitutionOrDefault() {
        return substitution != null ? substitution : "substitution-undefined";
    }
}
