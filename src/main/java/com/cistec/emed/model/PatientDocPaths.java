package com.cistec.emed.model;

import java.nio.file.Path;
import java.util.List;

public record PatientDocPaths(
        PatientInfo patient,
        List<Path> docPaths) {
}
