package com.cistec.emed.model.history;

public enum MutationType {
    NEW,
    CHANGED, // dose and/or schema changed
    PAUSED,
    CONTINUED,
    CANCELLED,
    REPLACED, // medication changed
    COMMENTED
}
