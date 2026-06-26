package org.airtribe.smartparking.model;

import org.airtribe.smartparking.enums.VehicleType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ParkingTransaction {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String transactionId;
    private final String ticketId;
    private final String licensePlate;
    private final String spotId;
    private final VehicleType vehicleType;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double fee;
    private String status;

    public ParkingTransaction(String transactionId, String ticketId, String licensePlate,
                               String spotId, VehicleType vehicleType, LocalDateTime entryTime) {
        this.transactionId = transactionId;
        this.ticketId = ticketId;
        this.licensePlate = licensePlate;
        this.spotId = spotId;
        this.vehicleType = vehicleType;
        this.entryTime = entryTime;
        this.status = "ACTIVE";
    }

    public void complete(LocalDateTime exitTime, double fee) {
        this.exitTime = exitTime;
        this.fee = fee;
        this.status = "COMPLETED";
    }

    public String getTransactionId() { return transactionId; }
    public String getTicketId() { return ticketId; }
    public String getLicensePlate() { return licensePlate; }
    public String getSpotId() { return spotId; }
    public VehicleType getVehicleType() { return vehicleType; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public double getFee() { return fee; }
    public String getStatus() { return status; }

    public String toTableRow() {
        String exit = exitTime != null ? exitTime.format(FMT) : "-".repeat(19);
        String feeStr = status.equals("COMPLETED") ? String.format("Rs.%.2f", fee) : "---";
        return String.format("| %-12s | %-10s | %-15s | %-10s | %-12s | %-19s | %-19s | %-10s | %-9s |",
                transactionId, ticketId, licensePlate, spotId,
                vehicleType.getDisplayName(), entryTime.format(FMT), exit, feeStr, status);
    }
}
