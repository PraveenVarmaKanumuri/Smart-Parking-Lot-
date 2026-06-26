package org.airtribe.smartparking.strategy;

public interface FeeStrategy {
    double calculateFee(long durationMinutes);
    double getHourlyRate();
    String getRateDescription();
}
