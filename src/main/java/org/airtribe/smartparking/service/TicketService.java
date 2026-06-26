package org.airtribe.smartparking.service;

import org.airtribe.smartparking.model.ParkingSpot;
import org.airtribe.smartparking.model.Ticket;
import org.airtribe.smartparking.model.Vehicle;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

public class TicketService {
    private static final AtomicLong counter = new AtomicLong(0);

    private TicketService() {}

    public static Ticket issueTicket(Vehicle vehicle, ParkingSpot spot) {
        String ticketId = String.format("TKT-%05d", counter.incrementAndGet());
        return new Ticket(ticketId, vehicle, spot, LocalDateTime.now());
    }
}
