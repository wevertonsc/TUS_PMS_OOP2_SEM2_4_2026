package tus.oop2.parking.domain;

import java.time.LocalDateTime;
import java.util.UUID;

public record ParkingTicket(
        String ticketId,
        String vehiclePlate,
        LocalDateTime entryTime,
        int spotNumber
) {
    public ParkingTicket {
        if (spotNumber < 1 || spotNumber > 50) {
            throw new IllegalArgumentException("Spot number must be between 1 and 50");
        }
    }

    public ParkingTicket(String vehiclePlate, int spotNumber) {
        this(UUID.randomUUID().toString().substring(0, 8),
                vehiclePlate,
                LocalDateTime.now(),
                spotNumber);
    }

    public long getParkingDurationHours() {
        return java.time.Duration.between(entryTime, LocalDateTime.now()).toHours();
    }
}