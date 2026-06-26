package org.airtribe.smartparking.model;

import org.airtribe.smartparking.enums.VehicleType;

public class Vehicle {
    private final String vehicleId;
    private final String licensePlate;
    private final VehicleType vehicleType;

    public Vehicle(String vehicleId, String licensePlate, VehicleType vehicleType) {
        this.vehicleId = vehicleId;
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
    }

    public String getVehicleId() { return vehicleId; }
    public String getLicensePlate() { return licensePlate; }
    public VehicleType getVehicleType() { return vehicleType; }

    @Override
    public String toString() {
        return String.format("[%s] %s (id=%s)", vehicleType.getDisplayName(), licensePlate, vehicleId.substring(0, 8));
    }
}
