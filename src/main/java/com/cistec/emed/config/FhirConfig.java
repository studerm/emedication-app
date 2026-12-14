package com.cistec.emed.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithName;

@ConfigMapping(prefix = "application.fhir")
public interface FhirConfig {
    @WithName("resource-base-path")
    String getResourceBasePath();
}
