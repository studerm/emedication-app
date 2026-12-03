package com.cistec.emed.ui.util;

import io.quarkus.qute.TemplateExtension;
import org.hl7.fhir.r4.model.Identifier;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@TemplateExtension
public class ExtensionMethods {

    public static String uiText(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return formatter.format(dateTime);
    }

}
