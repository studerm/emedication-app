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
public class Dosage {
    String route; // system|code
    String method; // system|code
    BigDecimal doseValue;
    String doseUnit; // system|code

    public void setRoute(String system, String code) {
        this.route = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getRouteOrDefault() {
        return route != null ? route : "route-undefined";
    }

    public void setMethod(String system, String code) {
        this.method = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getMethodOrDefault() {
        return method != null ? method : "method-undefined";
    }

    public void setDoseUnit(String system, String code) {
        this.doseUnit = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getDoseUnitOrDefault() {
        return doseUnit != null ? doseUnit : "doseunit-undefined";
    }
}
