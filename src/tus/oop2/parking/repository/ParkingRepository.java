package tus.oop2.parking.repository;

import tus.oop2.parking.domain.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory repository using ConcurrentHashMap for thread safety.
 * Stores vehicles, parking tickets, spots, and domain event log.
 */
public class ParkingRepository {

    private final Map<String, Vehicle>       vehicles      = new ConcurrentHashMap<>();
    private final Map<String, ParkingTicket> activeTickets = new ConcurrentHashMap<>();
    private final Map<String, ParkingTicket> ticketHistory = new ConcurrentHashMap<>();
    private final Map<Integer, ParkingSpot>  spots         = new ConcurrentHashMap<>();

    /** EVENT LOG – used by ReportService and event history feature */
    private final List<VehicleEvent> eventLog = new CopyOnWriteArrayList<>();

    public ParkingRepository() {
        for (int i = 1; i <= 50; i++) {
            spots.put(i, new ParkingSpot(i));
        }
    }

    // ─── Vehicle ─────────────────────────────────────────────────────────────

    public Optional<Vehicle> findVehicleByPlate(String plate) {
        return Optional.ofNullable(vehicles.get(plate.toUpperCase()));
    }

    public void saveVehicle(Vehicle vehicle) {
        vehicles.put(vehicle.getPlate(), vehicle);
    }

    public Collection<Vehicle> getAllVehicles() {
        return vehicles.values();
    }

    // ─── Tickets ─────────────────────────────────────────────────────────────

    public Optional<ParkingTicket> findActiveTicket(String ticketId) {
        return Optional.ofNullable(activeTickets.get(ticketId));
    }

    public void saveActiveTicket(ParkingTicket ticket) {
        activeTickets.put(ticket.ticketId(), ticket);
    }

    public void moveTicketToHistory(ParkingTicket ticket) {
        activeTickets.remove(ticket.ticketId());
        ticketHistory.put(ticket.ticketId(), ticket);
    }

    public Collection<ParkingTicket> getActiveTickets() {
        return activeTickets.values();
    }

    public Collection<ParkingTicket> getTicketHistory() {
        return ticketHistory.values();
    }

    // ─── Spots ───────────────────────────────────────────────────────────────

    public Optional<ParkingSpot> findAvailableSpot() {
        return spots.values().stream()
                .filter(spot -> !spot.isOccupied())
                .findFirst();
    }

    public Optional<ParkingSpot> findSpotByTicketId(String ticketId) {
        return spots.values().stream()
                .filter(spot -> ticketId.equals(spot.getCurrentTicketId()))
                .findFirst();
    }

    public Map<Integer, ParkingSpot> getAllSpots() {
        return spots;
    }

    // ─── Revenue ─────────────────────────────────────────────────────────────

    public double getTotalRevenue() {
        return ticketHistory.values().stream()
                .mapToDouble(ticket -> {
                    var vehicle = vehicles.get(ticket.vehiclePlate());
                    if (vehicle != null && ticket.entryTime() != null) {
                        long hours = java.time.Duration
                                .between(ticket.entryTime(), java.time.LocalDateTime.now())
                                .toHours();
                        return vehicle.calculateFee(Math.max(1, hours));
                    }
                    return 0.0;
                })
                .sum();
    }

    // ─── Events ──────────────────────────────────────────────────────────────

    public void addEvent(VehicleEvent event) {
        eventLog.add(event);
    }

    public List<VehicleEvent> getEventLog() {
        return Collections.unmodifiableList(eventLog);
    }
}
