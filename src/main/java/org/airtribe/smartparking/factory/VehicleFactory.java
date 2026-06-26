package org.airtribe.smartparking.factory;

import org.airtribe.smartparking.enums.VehicleType;
import org.airtribe.smartparking.model.Vehicle;

import java.util.UUID;

public class VehicleFactory {

    private VehicleFactory() {}

    public static Vehicle createVehicle(String licensePlate, VehicleType type) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("License plate cannot be null or blank.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Vehicle type cannot be null.");
        }
        return new Vehicle(UUID.randomUUID().toString(), licensePlate.trim().toUpperCase(), type);
    }
}
