package org.airtribe.smartparking.enums;

public enum SpotType {
    SMALL("Small (Motorcycle)"),
    MEDIUM("Medium (Car)"),
    LARGE("Large (Bus)");

    private final String label;

    SpotType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
