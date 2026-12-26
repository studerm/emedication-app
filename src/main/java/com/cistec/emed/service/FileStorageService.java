package com.cistec.emed.service;

import com.cistec.emed.config.StorageConfig;
import com.cistec.emed.model.PatientDocPaths;
import com.cistec.emed.model.PatientInfo;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

@ApplicationScoped
public class FileStorageService {
    // TODO: introduce specific exception type/s

    @Inject
    StorageConfig config;

    private static final String DIRECTORY_NAME_SEPARATOR = "_";

    public List<PatientInfo> getPatientInfoList() throws IOException {
        try (Stream<Path> stream = Files.list(Paths.get(config.getBaseDirectory()))) {
            return stream.filter(Files::isDirectory)
                    .map(this::toPatientInfo)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(PatientInfo::lastName).thenComparing(PatientInfo::firstName))
                    .toList();
        }
    }

    public PatientDocPaths getPatientDocPaths(String pid) throws IOException {
        Path patientDirPath;
        try (Stream<Path> stream = Files.find(Paths.get(config.getBaseDirectory()), 1,
                        (p, fileAttrs) -> isDirectoryForPatient(p, pid))) {
            patientDirPath = stream
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Data directory not found for pid: " + pid));
        }

        PatientInfo patientInfo = toPatientInfo(patientDirPath);
        List<Path> docPaths;
        try (Stream<Path> stream = Files.list(patientDirPath)) {
            docPaths = stream
                    .filter(file -> !Files.isDirectory(file))
                    .filter(file -> {
                        String fileName = file.getFileName().toString().toLowerCase();
                        return fileName.endsWith(".json") || fileName.endsWith(".xml");
                    })
                    .toList();
        }
        return new PatientDocPaths(patientInfo, docPaths);
    }

    private PatientInfo toPatientInfo(Path path) {
        // directory format: PID_LastName_FirstName (later: ..._sex_birthDate)
        try {
            String[] dirNameParts = path.getFileName().toString().split(DIRECTORY_NAME_SEPARATOR);
            return new PatientInfo(dirNameParts[0], dirNameParts[1], dirNameParts[2]);
        } catch (Exception e) {
            Log.info("Failed to parse PatientInfo for path: " + path, e);
        }
        return null;
    }

    private boolean isDirectoryForPatient(Path path, String pid) {
        boolean isDir = Files.isDirectory(path);
        boolean startsWithPid = path.getFileName().toString().startsWith(pid.toUpperCase());
        return isDir && startsWithPid;
    }

}
