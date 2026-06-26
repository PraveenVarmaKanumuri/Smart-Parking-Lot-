package org.airtribe.smartparking.exception;

import org.airtribe.smartparking.enums.SpotType;

public class ParkingLotFullException extends RuntimeException {
    public ParkingLotFullException(SpotType spotType) {
        super("No " + spotType + " spots available. Parking lot is full for " + spotType.getLabel() + " vehicles.");
    }
}
