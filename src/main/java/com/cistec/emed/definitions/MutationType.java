package com.cistec.emed.definitions;

public enum MutationType {
    NEW,
    CHANGED, // dose and/or schema changed
    PAUSED,
    CONTINUED,
    CANCELLED,
    REPLACED, // medication changed
    COMMENTED
}
