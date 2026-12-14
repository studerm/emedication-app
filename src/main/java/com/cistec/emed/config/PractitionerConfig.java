package com.cistec.emed.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithName;

import java.util.List;

@ConfigMapping(prefix = "application.hpd")
public interface PractitionerConfig {
    interface PractionerInfo {
        @WithName("practitioner-gln")
        String getPractionerGLN();
        @WithName("practitioner-lastname")
        String getPractitionerLastname();
        @WithName("practitioner-firstname")
        String getPractitionerFirstname();
        @WithName("organization-gln")
        String getOrganisationGLN();
        @WithName("organization-name")
        String getOrganisationName();
        @WithName("relation-uuid")
        String getRelationUuid();
    }

    @WithName("practitioners")
    List<PractionerInfo> getPractitionerList();
}
