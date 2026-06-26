# Low-Level Design — Smart Parking Lot

---

## 1. Class Diagram

```
                        ┌─────────────────┐
                        │   ParkingLot    │  <<Singleton>>
                        │─────────────────│
                        │ - name          │
                        │ - levels        │
                        │ - spotsByType   │──────────────────────┐
                        │ - activeTickets │                      │
                        │ - vehicleToTicket                      │
                        │ - transactionLog│                      │
                        │ - rwLock        │                      │
                        │─────────────────│            ┌─────────▼──────────┐
                        │ + checkIn()     │            │    ParkingSpot     │
                        │ + checkOut()    │            │────────────────────│
                        │ + displayStatus()            │ - spotId           │
                        └────────┬────────┘            │ - spotType         │
                                 │                     │ - level, position  │
                  ┌──────────────┼──────────────┐      │ - status (volatile)│
                  │              │              │      │ - spotLock         │
         ┌────────▼──┐  ┌───────▼────┐  ┌──────▼───┐  │────────────────────│
         │FeeCalculator│ │ParkingStrategy│ │TicketService│ + tryOccupy()     │
         │───────────│  │────────────│  │──────────│  │ + free()           │
         │- strategies│  │+ allocate()│  │+ issueTicket│ └────────────────────┘
         │+ calculate()│  └───────────┘  └──────────┘
         └─────┬─────┘
               │
    ┌──────────┼──────────┐
    │          │          │
┌───▼───┐ ┌───▼───┐ ┌────▼──┐
│Moto   │ │Car    │ │Bus    │     ← FeeStrategy implementations
│Fee    │ │Fee    │ │Fee    │
│Strategy│ │Strategy│ │Strategy│
└───────┘ └───────┘ └───────┘
```

---

## 2. Design Patterns Used

### Singleton — `ParkingLot`

The entire parking lot is one instance shared across all threads.

```java
private static volatile ParkingLot instance;
private static final Object INIT_LOCK = new Object();

public static ParkingLot getInstance(String name, ...) {
    if (instance == null) {                  // first check — no lock (fast path)
        synchronized (INIT_LOCK) {
            if (instance == null) {          // second check — under lock
                instance = new ParkingLot(...);
            }
        }
    }
    return instance;
}
```

**Why double-checked locking?**
Without the outer `null` check, every `getInstance()` call would acquire the lock — unnecessary overhead once the instance is created. The `volatile` keyword ensures the instance write is visible to all threads immediately (prevents instruction reordering).

---

### Strategy Pattern — Fee Calculation

Fee rules differ per vehicle type and can change independently.

```
FeeStrategy (interface)
    ├── MotorcycleFeeStrategy  → Rs. 10/hr
    ├── CarFeeStrategy         → Rs. 20/hr
    └── BusFeeStrategy         → Rs. 50/hr
```

`FeeCalculator` holds an `EnumMap<VehicleType, FeeStrategy>` and delegates:

```java
public double calculate(VehicleType type, LocalDateTime entry, LocalDateTime exit) {
    long minutes = ChronoUnit.MINUTES.between(entry, exit);
    return strategies.get(type).calculateFee(minutes);
}
```

To add a new vehicle type (e.g., Truck), implement `FeeStrategy` and add one entry to the map — no changes elsewhere.

---

### Strategy Pattern — Spot Allocation

The allocation algorithm is injected into `ParkingLot` via the `ParkingStrategy` interface, making it swappable.

```
ParkingStrategy (interface)
    └── NearestFirstStrategy   ← current implementation
```

Future strategies (random, floor-preference, handicapped-priority) can be added without touching `ParkingLot`.

---

### Factory Pattern — `VehicleFactory`

Centralises vehicle creation — UUID generation and input validation happen in one place.

```java
public static Vehicle createVehicle(String licensePlate, VehicleType type) {
    // validates input, generates UUID, returns Vehicle
}
```

`Main.java` never calls `new Vehicle()` directly.

---

## 3. Data Model

### Entities (in-memory, mirrors a relational DB schema)

**`Vehicle`**
```
vehicleId     : String   (UUID — primary key)
licensePlate  : String   (unique)
vehicleType   : VehicleType
```

**`ParkingSpot`**
```
spotId        : String   (e.g. "L1-M-003" — floor, type, number)
spotType      : SpotType
level         : int      (floor number 1–5)
position      : int      (sort key for nearest-first ordering)
status        : SpotStatus (AVAILABLE / OCCUPIED)
```

**`Ticket`**
```
ticketId      : String   (e.g. "TKT-00001")
vehicle       : Vehicle  (FK)
parkingSpot   : ParkingSpot (FK)
entryTime     : LocalDateTime
exitTime      : LocalDateTime (null until check-out)
fee           : double   (0 until check-out)
```

**`ParkingTransaction`** (audit log / DB transactions table)
```
transactionId : String
ticketId      : String
licensePlate  : String
spotId        : String
vehicleType   : VehicleType
entryTime     : LocalDateTime
exitTime      : LocalDateTime
fee           : double
status        : String   ("ACTIVE" | "COMPLETED")
```

### Relationships
```
Vehicle      1 ──── 0..1  Ticket
ParkingSpot  1 ──── 0..1  Ticket
Ticket       1 ──── 1     ParkingTransaction
```

---

## 4. Spot Allocation Algorithm

### Data Structure

At initialisation, spots are built per `SpotType` and stored in a sorted `List<ParkingSpot>`:

```
spotsByType = {
  SMALL  → [L1-S-001(pos=0), L1-S-002(pos=1), ..., L5-S-010(pos=49)]
  MEDIUM → [L1-M-001(pos=0), ..., L5-M-015(pos=74)]
  LARGE  → [L1-L-001(pos=0), ..., L5-L-005(pos=24)]
}
```

Position formula:
```
position = (level - 1) * spotsPerLevel + indexWithinLevel
```

Level 1 spots always have lower positions than Level 2, so lower floors are preferred automatically — no separate sorting needed.

### NearestFirstStrategy

```java
public Optional<ParkingSpot> allocate(List<ParkingSpot> spots) {
    for (ParkingSpot spot : spots) {
        if (spot.tryOccupy()) {       // atomic claim
            return Optional.of(spot);
        }
    }
    return Optional.empty();
}
```

- **Time complexity:** O(n) worst case (all spots occupied), O(1) best case (first spot free)
- `tryOccupy()` is the atomic "check + claim" — prevents two threads from both seeing AVAILABLE and both taking the same spot

---

## 5. Fee Calculation Logic

### Billing Rule
```
hoursCharged = Math.ceil(durationMinutes / 60.0)   // round up to next full hour
fee          = hoursCharged × hourlyRate
minimum      = 1 hour (Math.max(durationMinutes, 1))
```

### Examples

| Vehicle | Duration | Hours Billed | Fee |
|---|---|---|---|
| Motorcycle | 90 min | ceil(90/60) = 2 | Rs. 20 |
| Car | 45 min | ceil(45/60) = 1 | Rs. 20 |
| Bus | 3 hr 5 min (185 min) | ceil(185/60) = 4 | Rs. 200 |
| Car | 0 min (immediate) | max(0,1) → 1 | Rs. 20 |

---

## 6. Concurrency Model

### The Problem
Multiple vehicles can arrive or leave at the same time. Without synchronisation:
- Two threads could both see the same spot as AVAILABLE and both claim it (double-booking)
- Ticket counters could produce duplicate IDs
- Availability counts could be stale when read

### Solution: Layered Locking

```
Layer 1 — ParkingLot level (ReentrantReadWriteLock)
    writeLock → checkIn(), checkOut()        only one writer at a time
    readLock  → displayStatus(), getAvailableCounts()  multiple readers allowed

Layer 2 — ParkingSpot level (ReentrantLock per spot)
    tryOccupy() / free()                     atomic status transitions per spot

Layer 3 — TicketService (AtomicLong)
    counter.incrementAndGet()               lock-free ticket ID generation

Layer 4 — ParkingLot.getInstance() (synchronized block)
    double-checked locking with INIT_LOCK   safe singleton creation
```

### Why ReadWriteLock?

A plain `synchronized` block would block all readers even when only reads are happening. `ReentrantReadWriteLock` allows concurrent reads (e.g., multiple display threads) while still serialising writes (check-in/out).

### `volatile` on `ParkingSpot.status`

```java
private volatile SpotStatus status;
```

Ensures a thread reading `status` always sees the latest value written by another thread, without needing to acquire a lock. This matters for `isAvailable()` checks under the read lock.

### Proof of Correctness (from demo output)
```
Medium spots BEFORE: 74
10 threads released simultaneously...
Medium spots AFTER : 64
Spots taken        : 10
No double-booking  : PASS
```

---

## 7. Exception Handling

| Exception | When thrown |
|---|---|
| `VehicleAlreadyParkedException` | `checkIn()` called for a vehicle that is already parked |
| `InvalidTicketException` | `checkOut()` called with an unknown or already-used ticket ID |
| `ParkingLotFullException` | No available spot of the required type when a vehicle tries to enter |

All three extend `RuntimeException` so callers are not forced to declare them but can catch them where needed.
