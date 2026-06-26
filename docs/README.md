# Smart Parking Lot System

A Low-Level Design (LLD) implementation of a Smart Parking Lot backend in plain Java.

---

## Overview

This system manages vehicle entry and exit for a multi-floor parking lot. It automatically assigns parking spots based on vehicle size, tracks time spent, calculates fees on exit, and handles multiple vehicles checking in or out at the same time.

---

## How to Run

**Prerequisites:** Java 11+ and Gradle installed (or use the included Gradle wrapper)

```bash
# From the project root
./gradlew run          # Linux / Mac
.\gradlew.bat run      # Windows
```

The `Main.java` demonstrates the full system — check-ins, check-outs, real-time availability, concurrency test, and transaction log.

---

## Project Structure

```
src/main/java/org/airtribe/smartparking/
│
├── Main.java                        ← Entry point / demo
│
├── enums/
│   ├── VehicleType.java             ← MOTORCYCLE, CAR, BUS
│   ├── SpotType.java                ← SMALL, MEDIUM, LARGE
│   └── SpotStatus.java              ← AVAILABLE, OCCUPIED
│
├── model/
│   ├── Vehicle.java                 ← Vehicle data
│   ├── ParkingSpot.java             ← Spot with thread-safe status
│   ├── Ticket.java                  ← Issued on check-in, updated on check-out
│   └── ParkingTransaction.java      ← Audit trail (mirrors a DB row)
│
├── exception/
│   ├── ParkingLotFullException.java
│   ├── InvalidTicketException.java
│   └── VehicleAlreadyParkedException.java
│
├── strategy/
│   ├── FeeStrategy.java             ← Interface for fee calculation
│   ├── MotorcycleFeeStrategy.java   ← Rs.10/hr
│   ├── CarFeeStrategy.java          ← Rs.20/hr
│   ├── BusFeeStrategy.java          ← Rs.50/hr
│   ├── ParkingStrategy.java         ← Interface for spot allocation
│   └── NearestFirstStrategy.java    ← Lowest floor, lowest position first
│
├── factory/
│   └── VehicleFactory.java          ← Creates Vehicle with UUID
│
└── service/
    ├── TicketService.java           ← Issues tickets with AtomicLong IDs
    ├── FeeCalculator.java           ← Delegates to FeeStrategy
    └── ParkingLot.java              ← Singleton, central coordinator
```

---

## Parking Lot Configuration (Demo)

| Parameter | Value |
|---|---|
| Floors | 5 |
| Small spots / floor | 10 (50 total) |
| Medium spots / floor | 15 (75 total) |
| Large spots / floor | 5 (25 total) |
| **Total spots** | **150** |

---

## Fee Rates

| Vehicle | Spot Size | Rate | Billing |
|---|---|---|---|
| Motorcycle | Small | Rs. 10 / hr | Ceiling to next full hour |
| Car | Medium | Rs. 20 / hr | Ceiling to next full hour |
| Bus | Large | Rs. 50 / hr | Ceiling to next full hour |

> Example: A car parked for 1 hr 10 min is billed for 2 hrs → Rs. 40

---

## Features Demonstrated in Main.java

1. Vehicle check-in with automatic spot assignment (lowest floor first)
2. Real-time availability display after each operation
3. Check-out with fee calculation and receipt printing
4. Exception handling — duplicate vehicle, invalid ticket
5. Concurrency test — 10 threads checking in simultaneously with before/after count verification

---

## Design Documentation

See [LLD.md](LLD.md) for the full Low-Level Design — class hierarchy, design patterns, concurrency model, and allocation algorithm.
