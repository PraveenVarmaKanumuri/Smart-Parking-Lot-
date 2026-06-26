package org.airtribe.smartparking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Ticket {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSpot parkingSpot;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double fee;

    public Ticket(String ticketId, Vehicle vehicle, ParkingSpot parkingSpot, LocalDateTime entryTime) {
        this.ticketId = ticketId;
        this.vehicle = vehicle;
        this.parkingSpot = parkingSpot;
        this.entryTime = entryTime;
        this.fee = 0.0;
    }

    public boolean isActive() { return exitTime == null; }

    public String getTicketId() { return ticketId; }
    public Vehicle getVehicle() { return vehicle; }
    public ParkingSpot getParkingSpot() { return parkingSpot; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public double getFee() { return fee; }

    public void setExitTime(LocalDateTime exitTime) { this.exitTime = exitTime; }
    public void setFee(double fee) { this.fee = fee; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("+-------------------------------------------------+\n");
        sb.append(String.format("| Ticket ID   : %-33s|\n", ticketId));
        sb.append(String.format("| Vehicle     : %-33s|\n", vehicle.getLicensePlate() + " (" + vehicle.getVehicleType().getDisplayName() + ")"));
        sb.append(String.format("| Spot        : %-33s|\n", parkingSpot.getSpotId()));
        sb.append(String.format("| Entry Time  : %-33s|\n", entryTime.format(FMT)));
        if (exitTime != null) {
            sb.append(String.format("| Exit Time   : %-33s|\n", exitTime.format(FMT)));
            sb.append(String.format("| Fee         : Rs. %-30.2f|\n", fee));
        }
        sb.append("+-------------------------------------------------+");
        return sb.toString();
    }
}
