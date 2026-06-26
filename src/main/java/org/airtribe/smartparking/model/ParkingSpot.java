package org.airtribe.smartparking.model;

import org.airtribe.smartparking.enums.SpotStatus;
import org.airtribe.smartparking.enums.SpotType;

import java.util.concurrent.locks.ReentrantLock;

public class ParkingSpot {
    private final String spotId;
    private final SpotType spotType;
    private final int level;
    private final int position;
    private volatile SpotStatus status;
    private final ReentrantLock spotLock;

    public ParkingSpot(String spotId, SpotType spotType, int level, int position) {
        this.spotId = spotId;
        this.spotType = spotType;
        this.level = level;
        this.position = position;
        this.status = SpotStatus.AVAILABLE;
        this.spotLock = new ReentrantLock();
    }

    public boolean tryOccupy() {
        spotLock.lock();
        try {
            if (status == SpotStatus.AVAILABLE) {
                status = SpotStatus.OCCUPIED;
                return true;
            }
            return false;
        } finally {
            spotLock.unlock();
        }
    }

    public void free() {
        spotLock.lock();
        try {
            status = SpotStatus.AVAILABLE;
        } finally {
            spotLock.unlock();
        }
    }

    public boolean isAvailable() { return status == SpotStatus.AVAILABLE; }

    public String getSpotId() { return spotId; }
    public SpotType getSpotType() { return spotType; }
    public int getLevel() { return level; }
    public int getPosition() { return position; }
    public SpotStatus getStatus() { return status; }

    @Override
    public String toString() {
        return String.format("Spot[%s | %s | %s | floor=%d]", spotId, spotType, status, level);
    }
}
