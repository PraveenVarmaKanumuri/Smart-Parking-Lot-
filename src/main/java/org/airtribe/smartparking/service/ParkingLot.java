package org.airtribe.smartparking.service;

import org.airtribe.smartparking.enums.SpotType;
import org.airtribe.smartparking.enums.VehicleType;
import org.airtribe.smartparking.exception.InvalidTicketException;
import org.airtribe.smartparking.exception.ParkingLotFullException;
import org.airtribe.smartparking.exception.VehicleAlreadyParkedException;
import org.airtribe.smartparking.model.ParkingSpot;
import org.airtribe.smartparking.model.ParkingTransaction;
import org.airtribe.smartparking.model.Ticket;
import org.airtribe.smartparking.model.Vehicle;
import org.airtribe.smartparking.strategy.NearestFirstStrategy;
import org.airtribe.smartparking.strategy.ParkingStrategy;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ParkingLot {

    // --- Singleton ---
    private static volatile ParkingLot instance;
    private static final Object INIT_LOCK = new Object();

    // --- Config ---
    private final String name;
    private final int levels;

    // --- State ---
    private final EnumMap<SpotType, List<ParkingSpot>> spotsByType;
    private final Map<String, Ticket> activeTickets;
    private final Map<String, String> vehicleToTicket;
    private final List<ParkingTransaction> transactionLog;
    private final AtomicLong txCounter = new AtomicLong(0);

    // --- Collaborators ---
    private final ParkingStrategy parkingStrategy;
    private final FeeCalculator feeCalculator;

    // --- Concurrency ---
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final ReentrantReadWriteLock.ReadLock readLock = rwLock.readLock();
    private final ReentrantReadWriteLock.WriteLock writeLock = rwLock.writeLock();

    private ParkingLot(String name, int levels,
                       int smallPerLevel, int mediumPerLevel, int largePerLevel,
                       ParkingStrategy strategy, FeeCalculator feeCalculator) {
        this.name = name;
        this.levels = levels;
        this.parkingStrategy = strategy;
        this.feeCalculator = feeCalculator;
        this.activeTickets = new HashMap<>();
        this.vehicleToTicket = new HashMap<>();
        this.transactionLog = new ArrayList<>();

        this.spotsByType = new EnumMap<>(SpotType.class);
        spotsByType.put(SpotType.SMALL,  buildSpots(SpotType.SMALL,  levels, smallPerLevel));
        spotsByType.put(SpotType.MEDIUM, buildSpots(SpotType.MEDIUM, levels, mediumPerLevel));
        spotsByType.put(SpotType.LARGE,  buildSpots(SpotType.LARGE,  levels, largePerLevel));
    }

    public static ParkingLot getInstance(String name, int levels,
                                          int smallPerLevel, int mediumPerLevel, int largePerLevel) {
        if (instance == null) {
            synchronized (INIT_LOCK) {
                if (instance == null) {
                    instance = new ParkingLot(name, levels, smallPerLevel, mediumPerLevel, largePerLevel,
                            new NearestFirstStrategy(), new FeeCalculator());
                }
            }
        }
        return instance;
    }

    public static ParkingLot getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ParkingLot has not been initialized. Call getInstance(...) with config first.");
        }
        return instance;
    }

    // For testing / demo reset only
    public static void resetInstance() {
        synchronized (INIT_LOCK) {
            instance = null;
        }
    }

    // --- Public API ---

    public Ticket checkIn(Vehicle vehicle) {
        writeLock.lock();
        try {
            if (vehicleToTicket.containsKey(vehicle.getLicensePlate())) {
                throw new VehicleAlreadyParkedException(vehicle.getLicensePlate());
            }

            SpotType required = vehicle.getVehicleType().getRequiredSpotType();
            List<ParkingSpot> candidates = spotsByType.get(required);
            ParkingSpot spot = parkingStrategy.allocate(candidates)
                    .orElseThrow(() -> new ParkingLotFullException(required));

            Ticket ticket = TicketService.issueTicket(vehicle, spot);
            activeTickets.put(ticket.getTicketId(), ticket);
            vehicleToTicket.put(vehicle.getLicensePlate(), ticket.getTicketId());

            String txId = String.format("TXN-%05d", txCounter.incrementAndGet());
            ParkingTransaction tx = new ParkingTransaction(txId, ticket.getTicketId(),
                    vehicle.getLicensePlate(), spot.getSpotId(),
                    vehicle.getVehicleType(), ticket.getEntryTime());
            transactionLog.add(tx);

            return ticket;
        } finally {
            writeLock.unlock();
        }
    }

    public double checkOut(String ticketId) {
        writeLock.lock();
        try {
            Ticket ticket = activeTickets.get(ticketId);
            if (ticket == null || !ticket.isActive()) {
                throw new InvalidTicketException(ticketId);
            }

            LocalDateTime exitTime = LocalDateTime.now();
            double fee = feeCalculator.calculate(
                    ticket.getVehicle().getVehicleType(),
                    ticket.getEntryTime(),
                    exitTime);

            ticket.setExitTime(exitTime);
            ticket.setFee(fee);
            ticket.getParkingSpot().free();

            activeTickets.remove(ticketId);
            vehicleToTicket.remove(ticket.getVehicle().getLicensePlate());

            transactionLog.stream()
                    .filter(tx -> tx.getTicketId().equals(ticketId))
                    .findFirst()
                    .ifPresent(tx -> tx.complete(exitTime, fee));

            return fee;
        } finally {
            writeLock.unlock();
        }
    }

    public Map<SpotType, Integer> getAvailableCounts() {
        readLock.lock();
        try {
            Map<SpotType, Integer> counts = new EnumMap<>(SpotType.class);
            spotsByType.forEach((type, spots) -> {
                int available = (int) spots.stream().filter(ParkingSpot::isAvailable).count();
                counts.put(type, available);
            });
            return counts;
        } finally {
            readLock.unlock();
        }
    }

    public Map<SpotType, Integer> getTotalCounts() {
        readLock.lock();
        try {
            Map<SpotType, Integer> counts = new EnumMap<>(SpotType.class);
            spotsByType.forEach((type, spots) -> counts.put(type, spots.size()));
            return counts;
        } finally {
            readLock.unlock();
        }
    }

    public List<ParkingTransaction> getTransactionLog() {
        readLock.lock();
        try {
            return Collections.unmodifiableList(transactionLog);
        } finally {
            readLock.unlock();
        }
    }

    public Optional<Ticket> getActiveTicket(String ticketId) {
        readLock.lock();
        try {
            return Optional.ofNullable(activeTickets.get(ticketId));
        } finally {
            readLock.unlock();
        }
    }

    public void displayStatus() {
        readLock.lock();
        try {
            Map<SpotType, Integer> available = getAvailableCounts();
            Map<SpotType, Integer> total = getTotalCounts();
            System.out.println("\n=== [" + name + "] Real-Time Parking Availability ===");
            System.out.printf("  %-20s : %3d / %3d available%n",
                    SpotType.SMALL.getLabel(),  available.get(SpotType.SMALL),  total.get(SpotType.SMALL));
            System.out.printf("  %-20s : %3d / %3d available%n",
                    SpotType.MEDIUM.getLabel(), available.get(SpotType.MEDIUM), total.get(SpotType.MEDIUM));
            System.out.printf("  %-20s : %3d / %3d available%n",
                    SpotType.LARGE.getLabel(),  available.get(SpotType.LARGE),  total.get(SpotType.LARGE));
            System.out.println("==========================================\n");
        } finally {
            readLock.unlock();
        }
    }

    public String getName() { return name; }
    public int getLevels() { return levels; }
    public ParkingStrategy getParkingStrategy() { return parkingStrategy; }
    public FeeCalculator getFeeCalculator() { return feeCalculator; }

    // --- Private helpers ---

    private List<ParkingSpot> buildSpots(SpotType type, int levels, int countPerLevel) {
        String typeCode = type.name().charAt(0) + "";  // S, M, or L
        List<ParkingSpot> spots = new ArrayList<>();
        for (int lvl = 1; lvl <= levels; lvl++) {
            for (int i = 1; i <= countPerLevel; i++) {
                String spotId = String.format("L%d-%s-%03d", lvl, typeCode, i);
                int position = (lvl - 1) * countPerLevel + (i - 1);
                spots.add(new ParkingSpot(spotId, type, lvl, position));
            }
        }
        // Already ordered by level then index = ascending position = nearest first
        return spots;
    }
}
