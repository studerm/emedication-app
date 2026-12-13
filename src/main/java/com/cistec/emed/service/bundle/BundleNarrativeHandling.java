package com.cistec.emed.service.bundle;

public enum BundleNarrativeHandling {
    IGNORE, // don't touch existing narratives
    UPDATE, // re-generate and replace the narratives
    CLEAR // clear the narratives
}
