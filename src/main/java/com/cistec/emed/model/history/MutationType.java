package com.cistec.emed.model.history;

public enum MutationType {
    NEW,
    CONFIRMED,
    CHANGED, // dose and/or schema and/or medication changed
    // later: PAUSED,
    // later: CONTINUED,
    REFUSED,
    CANCELLED,
    COMMENTED
}
