package com.cistec.emed.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@NoArgsConstructor
@Getter
@Setter
public class Substitution {
    boolean substituted;
    String coding;

    public void setCoding(String system, String code) {
        this.coding = URLEncoder.encode(system + "|" + code, StandardCharsets.UTF_8);
    }

    public String getCodingOrDefault() {
        return coding != null ? coding : "substitution-undefined";
    }
}
