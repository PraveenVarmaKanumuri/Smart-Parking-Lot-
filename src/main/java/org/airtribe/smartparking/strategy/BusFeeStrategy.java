package org.airtribe.smartparking.strategy;

public class BusFeeStrategy implements FeeStrategy {
    private static final double HOURLY_RATE = 50.0;

    @Override
    public double calculateFee(long durationMinutes) {
        long minutes = Math.max(durationMinutes, 1);
        return Math.ceil(minutes / 60.0) * HOURLY_RATE;
    }

    @Override
    public double getHourlyRate() { return HOURLY_RATE; }

    @Override
    public String getRateDescription() { return "Rs.50/hr"; }
}
