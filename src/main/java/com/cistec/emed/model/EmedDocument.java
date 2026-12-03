package com.cistec.emed.model;

import com.cistec.emed.definitions.EmedDocumentType;
import org.hl7.fhir.r4.model.Composition;
import org.hl7.fhir.r4.model.Identifier;

import java.nio.file.Path;
import java.time.LocalDateTime;

public record EmedDocument(
        Identifier identifier,
        EmedDocumentType documentType,
        LocalDateTime dateTime,
        String status,
        Composition composition,
        Path path) {
}
