package org.airtribe.smartparking.service;

import org.airtribe.smartparking.enums.VehicleType;
import org.airtribe.smartparking.strategy.BusFeeStrategy;
import org.airtribe.smartparking.strategy.CarFeeStrategy;
import org.airtribe.smartparking.strategy.FeeStrategy;
import org.airtribe.smartparking.strategy.MotorcycleFeeStrategy;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;

public class FeeCalculator {
    private final Map<VehicleType, FeeStrategy> strategies;

    public FeeCalculator() {
        strategies = new EnumMap<>(VehicleType.class);
        strategies.put(VehicleType.MOTORCYCLE, new MotorcycleFeeStrategy());
        strategies.put(VehicleType.CAR, new CarFeeStrategy());
        strategies.put(VehicleType.BUS, new BusFeeStrategy());
    }

    public double calculate(VehicleType type, LocalDateTime entry, LocalDateTime exit) {
        long minutes = ChronoUnit.MINUTES.between(entry, exit);
        return strategies.get(type).calculateFee(minutes);
    }

    public FeeStrategy getStrategy(VehicleType type) {
        return strategies.get(type);
    }
}
