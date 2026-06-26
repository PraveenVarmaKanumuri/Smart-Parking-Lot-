package org.airtribe.smartparking.enums;

public enum VehicleType {
    MOTORCYCLE {
        @Override
        public SpotType getRequiredSpotType() { return SpotType.SMALL; }
        @Override
        public String getDisplayName() { return "Motorcycle"; }
    },
    CAR {
        @Override
        public SpotType getRequiredSpotType() { return SpotType.MEDIUM; }
        @Override
        public String getDisplayName() { return "Car"; }
    },
    BUS {
        @Override
        public SpotType getRequiredSpotType() { return SpotType.LARGE; }
        @Override
        public String getDisplayName() { return "Bus"; }
    };

    public abstract SpotType getRequiredSpotType();
    public abstract String getDisplayName();
}
