package com.cistec.emed.ui.util;

import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Medication;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@TemplateExtension
public class ExtensionMethods {

    public static String uiText(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return formatter.format(dateTime);
    }

    // -- CH:EMED specific methods ---

    public static String uiText(Medication medication) {
        CodeableConcept codeableConcept = medication.getCode();
        if (codeableConcept.hasCoding()) {
            Coding coding = codeableConcept.getCodingFirstRep();
            if (coding.hasDisplay()) {
                return coding.getDisplay();
            }
        }
        if (codeableConcept.hasText()) {
            return codeableConcept.getText();
        }
        return "?";
    }
}
