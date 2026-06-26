package org.airtribe.smartparking.strategy;

import org.airtribe.smartparking.model.ParkingSpot;

import java.util.List;
import java.util.Optional;

public class NearestFirstStrategy implements ParkingStrategy {

    @Override
    public Optional<ParkingSpot> allocate(List<ParkingSpot> spots) {
        for (ParkingSpot spot : spots) {
            if (spot.tryOccupy()) {
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    @Override
    public String strategyName() {
        return "Nearest-First (lowest floor, lowest position)";
    }
}
