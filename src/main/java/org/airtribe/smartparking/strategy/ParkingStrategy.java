package org.airtribe.smartparking.strategy;

import org.airtribe.smartparking.model.ParkingSpot;

import java.util.List;
import java.util.Optional;

public interface ParkingStrategy {
    Optional<ParkingSpot> allocate(List<ParkingSpot> spots);
    String strategyName();
}
