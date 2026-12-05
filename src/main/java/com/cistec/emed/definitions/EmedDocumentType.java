package com.cistec.emed.definitions;

import io.quarkus.qute.TemplateData;
import lombok.AllArgsConstructor;
import lombok.Getter;

@TemplateData(namespace = TemplateData.SIMPLENAME)
@AllArgsConstructor
@Getter
public enum EmedDocumentType {
    MEDICATION_TREATMENT_PLAN("77603-9", "761931002"),
    MEDICATION_PRESCRIPTION("57833-6", "761938008"),
    MEDICATION_DISPENSE("60593-1", "82291000195104"),
    PHARMACEUTICAL_ADVICE("61356-2", "419891008"),
    MEDICATION_LIST("56445-0", "721912009"),
    MEDICATION_CARD("56445-0", "736378000");

    private final String loincCode;
    private final String snomedCode;

    public static EmedDocumentType bySnomedCode(String code) {
        for (EmedDocumentType enumValue : values()) {
            if (enumValue.snomedCode.equals(code)) {
                return enumValue;
            }
        }
        throw new IllegalArgumentException("No EmedDocumentType with snomedCode=" + code);
    }
}
