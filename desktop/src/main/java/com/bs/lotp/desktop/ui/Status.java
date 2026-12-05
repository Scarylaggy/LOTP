package com.bs.lotp.desktop.ui;

public enum Status {
    UNAVAILABLE("Not available"),
    NOT_INSTALLED("Not installed"),
    INSTALLED("Installed"),
    UPDATE_AVAILABLE("Update available");

    public final String text;

    Status(String text) {
        this.text = text;
    }

    /**
     * Default table order: updates first, then installed, unavailable, not installed.
     */
    public int sortRank() {
        return switch (this) {
            case UPDATE_AVAILABLE -> 0;
            case INSTALLED -> 1;
            case UNAVAILABLE -> 2;
            case NOT_INSTALLED -> 3;
        };
    }
}
