package org.airtribe.smartparking;

import org.airtribe.smartparking.enums.SpotType;
import org.airtribe.smartparking.enums.VehicleType;
import org.airtribe.smartparking.exception.InvalidTicketException;
import org.airtribe.smartparking.exception.ParkingLotFullException;
import org.airtribe.smartparking.exception.VehicleAlreadyParkedException;
import org.airtribe.smartparking.factory.VehicleFactory;
import org.airtribe.smartparking.model.Ticket;
import org.airtribe.smartparking.model.Vehicle;
import org.airtribe.smartparking.service.ParkingLot;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    public static void main(String[] args) throws InterruptedException {

        // Initialize parking lot: 5 floors, 10 small / 15 medium / 5 large spots per floor
        ParkingLot lot = ParkingLot.getInstance("Airtribe Plaza Parking", 5, 10, 15, 5);

        System.out.println("=== Smart Parking Lot System ===");
        System.out.println("Lot: " + lot.getName() + " | Floors: " + lot.getLevels());
        lot.displayStatus();

        // Check in some vehicles
        Vehicle bike  = VehicleFactory.createVehicle("MH-01-AB-1234", VehicleType.MOTORCYCLE);
        Vehicle car1  = VehicleFactory.createVehicle("MH-02-CD-5678", VehicleType.CAR);
        Vehicle car2  = VehicleFactory.createVehicle("KA-03-EF-9012", VehicleType.CAR);
        Vehicle bus   = VehicleFactory.createVehicle("DL-04-GH-3456", VehicleType.BUS);

        Ticket bikeTicket = lot.checkIn(bike);
        System.out.println("Checked in: " + bike.getLicensePlate() + " -> " + bikeTicket.getParkingSpot().getSpotId() + " | " + bikeTicket.getTicketId());

        Ticket car1Ticket = lot.checkIn(car1);
        System.out.println("Checked in: " + car1.getLicensePlate() + " -> " + car1Ticket.getParkingSpot().getSpotId() + " | " + car1Ticket.getTicketId());

        Ticket car2Ticket = lot.checkIn(car2);
        System.out.println("Checked in: " + car2.getLicensePlate() + " -> " + car2Ticket.getParkingSpot().getSpotId() + " | " + car2Ticket.getTicketId());

        Ticket busTicket = lot.checkIn(bus);
        System.out.println("Checked in: " + bus.getLicensePlate() + " -> " + busTicket.getParkingSpot().getSpotId() + " | " + busTicket.getTicketId());

        // Show availability after check-ins
        System.out.println("\n-- Availability after check-ins --");
        lot.displayStatus();

        // Check out car1 and print the ticket with fee
        double fee = lot.checkOut(car1Ticket.getTicketId());
        System.out.println("Checked out: " + car1.getLicensePlate() + " | Fee: Rs." + fee);
        System.out.println(car1Ticket);

        // Show availability after check-out
        System.out.println("-- Availability after checkout --");
        lot.displayStatus();

        // Try checking in same vehicle again (should throw exception)
        System.out.println("-- Testing duplicate check-in --");
        try {
            lot.checkIn(bike);
        } catch (VehicleAlreadyParkedException e) {
            System.out.println("Caught: " + e.getMessage());
        }

        // Try invalid ticket
        System.out.println("\n-- Testing invalid ticket --");
        try {
            lot.checkOut("TKT-INVALID");
        } catch (InvalidTicketException e) {
            System.out.println("Caught: " + e.getMessage());
        }

        // Concurrency test - 10 cars checking in at the same time
        System.out.println("\n-- Concurrency Test: 10 cars checking in simultaneously --");
        int availableBeforeTest = lot.getAvailableCounts().get(SpotType.MEDIUM);
        System.out.println("Medium spots available BEFORE: " + availableBeforeTest);
        System.out.println("Releasing all 10 threads at once...\n");

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch  = new CountDownLatch(10);

        for (int i = 1; i <= 10; i++) {
            final int idx = i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // all 10 threads held here, released together
                    long startTime = System.currentTimeMillis();
                    Vehicle v = VehicleFactory.createVehicle("TEST-CAR-" + String.format("%03d", idx), VehicleType.CAR);
                    Ticket t = lot.checkIn(v);
                    System.out.printf("[Thread-%02d] checked in %s -> %s at %dms%n",
                            idx, v.getLicensePlate(), t.getParkingSpot().getSpotId(), startTime % 100000);
                } catch (ParkingLotFullException e) {
                    System.out.println("[Thread-" + idx + "] Lot full: " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("[Thread-" + idx + "] Error: " + e.getMessage());
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // all 10 threads released at the same instant
        doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        int availableAfterTest = lot.getAvailableCounts().get(SpotType.MEDIUM);
        System.out.println("\nMedium spots available AFTER : " + availableAfterTest);
        System.out.println("Spots taken by 10 concurrent threads: " + (availableBeforeTest - availableAfterTest));
        System.out.println("No double-booking: " + ((availableBeforeTest - availableAfterTest) == 10 ? "PASS" : "FAIL"));

        System.out.println("\n-- Final availability --");
        lot.displayStatus();

        // Print transaction log
        System.out.println("-- Transaction Log --");
        lot.getTransactionLog().forEach(tx -> System.out.println(tx.toTableRow()));
    }
}
