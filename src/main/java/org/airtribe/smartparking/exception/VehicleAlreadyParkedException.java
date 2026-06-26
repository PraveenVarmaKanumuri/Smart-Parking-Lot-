package org.airtribe.smartparking.exception;

public class VehicleAlreadyParkedException extends RuntimeException {
    public VehicleAlreadyParkedException(String licensePlate) {
        super("Vehicle '" + licensePlate + "' is already parked in the lot.");
    }
}
