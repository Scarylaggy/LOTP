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
}
