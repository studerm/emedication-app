package com.cistec.emed.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@NoArgsConstructor
@Getter
@Setter
public class Quantity {
    BigDecimal value;
    String unit;

    public void setUnit(String system, String code) {
        this.unit = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getUnitOrDefault() {
        return unit != null ? unit : "quantity-undefined";
    }
}
