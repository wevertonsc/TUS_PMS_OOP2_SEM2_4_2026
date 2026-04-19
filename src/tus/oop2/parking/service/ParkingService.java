package tus.oop2.parking.service;

import tus.oop2.parking.domain.*;
import tus.oop2.parking.repository.ParkingRepository;

import java.time.*;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/**
 * Core service demonstrating:
 * – Lambdas: Consumer, Predicate, Supplier, Function (Fundamentals)
 * – Stream terminal ops: min, max, count, findFirst, allMatch, anyMatch, noneMatch,
 *                        forEach, collect (groupingBy, partitioningBy, toMap) (Fundamentals)
 * – Stream intermediate ops: filter, distinct, limit, map, sorted (Fundamentals)
 * – Collectors.toMap (Fundamentals)
 * – Sealed classes used via pattern matching in Vehicle (Fundamentals)
 * – Date/Time API (Fundamentals)
 */
public class ParkingService {

    private final ParkingRepository repository;

    // SUPPLIER (Fundamentals) – lazy default locale supplier
    private final Supplier<Locale> localeSupplier = Locale::getDefault;

    // FUNCTION (Fundamentals) – transforms Vehicle to a summary string
    public final Function<Vehicle, String> vehicleSummary =
            v -> v.getPlate() + " | " + v.getModel() + " | " + v.getType()
                 + (v.isParked() ? " [PARKED]" : " [FREE]");

    // CONSUMER (Fundamentals) – prints vehicle info to stdout
    public final Consumer<Vehicle> printVehicle =
            v -> System.out.println("  " + vehicleSummary.apply(v));

    public ParkingService(ParkingRepository repository) {
        this.repository = repository;
    }

    // ─── Registration ────────────────────────────────────────────────────────

    public boolean registerVehicle(Vehicle vehicle) {
        if (repository.findVehicleByPlate(vehicle.getPlate()).isEmpty()) {
            repository.saveVehicle(vehicle);
            repository.addEvent(new VehicleEvent.VehicleRegistered(
                    vehicle.getPlate(), vehicle.getType(), LocalDateTime.now()));
            return true;
        }
        return false;
    }

    // ─── Parking ─────────────────────────────────────────────────────────────

    public ParkingTicket parkVehicle(String plate) {
        var vehicleOpt = repository.findVehicleByPlate(plate.toUpperCase());
        var spotOpt    = repository.findAvailableSpot();

        if (vehicleOpt.isPresent() && spotOpt.isPresent()) {
            var vehicle = vehicleOpt.get();
            var spot    = spotOpt.get();
            var ticket  = new ParkingTicket(vehicle.getPlate(), spot.getNumber());

            vehicle.setEntryTime(ticket.entryTime());
            vehicle.setCurrentTicketId(ticket.ticketId());
            spot.occupy(ticket.ticketId());
            repository.saveActiveTicket(ticket);
            repository.addEvent(new VehicleEvent.VehicleParked(
                    vehicle.getPlate(), ticket.ticketId(), spot.getNumber(), LocalDateTime.now()));
            return ticket;
        }
        return null;
    }

    // ─── Departure ───────────────────────────────────────────────────────────

    public Double removeVehicle(String ticketId) {
        var ticketOpt = repository.findActiveTicket(ticketId);
        if (ticketOpt.isEmpty()) return null;

        var ticket  = ticketOpt.get();
        var vehicle = repository.findVehicleByPlate(ticket.vehiclePlate()).orElseThrow();
        var spot    = repository.findSpotByTicketId(ticketId).orElseThrow();

        long hours = Duration.between(ticket.entryTime(), LocalDateTime.now()).toHours();
        double fee = vehicle.calculateFee(Math.max(1, hours));

        vehicle.setEntryTime(null);
        vehicle.setCurrentTicketId(null);
        spot.vacate();
        repository.moveTicketToHistory(ticket);
        repository.addEvent(new VehicleEvent.VehicleDeparted(
                vehicle.getPlate(), ticket.ticketId(), fee, LocalDateTime.now()));

        return fee;
    }

    // ─── Stream – Intermediate ops ──────────────────────────────────────────

    /** filter() + collect() – PREDICATE lambda (Fundamentals) */
    public List<Vehicle> filterVehicles(Predicate<Vehicle> predicate) {
        return repository.getAllVehicles().stream()
                .filter(predicate)
                .collect(Collectors.toList());
    }

    /** sorted() with external Comparator (Fundamentals) */
    public List<Vehicle> getSortedVehicles(Comparator<Vehicle> comparator) {
        return repository.getAllVehicles().stream()
                .sorted(comparator)
                .collect(Collectors.toList());
    }

    /** map() + distinct() + limit() (Fundamentals) */
    public List<String> getDistinctModels(int limit) {
        return repository.getAllVehicles().stream()
                .map(Vehicle::getModel)
                .distinct()
                .limit(limit)
                .collect(Collectors.toList());
    }

    // ─── Stream – Terminal ops ───────────────────────────────────────────────

    /** min() / max() by plate (Fundamentals) */
    public Optional<Vehicle> getFirstAlphabetically() {
        return repository.getAllVehicles().stream()
                .min(Comparator.comparing(Vehicle::getPlate));
    }

    public Optional<Vehicle> getLastAlphabetically() {
        return repository.getAllVehicles().stream()
                .max(Comparator.comparing(Vehicle::getPlate));
    }

    /** count() – total parked (Fundamentals) */
    public long countParked() {
        return repository.getAllVehicles().stream()
                .filter(Vehicle::isParked)
                .count();
    }

    /** findFirst() (Fundamentals) */
    public Optional<Vehicle> findFirstParked() {
        return repository.getAllVehicles().stream()
                .filter(Vehicle::isParked)
                .findFirst();
    }

    /** allMatch / anyMatch / noneMatch (Fundamentals) */
    public boolean allVehiclesRegistered() {
        return repository.getAllVehicles().stream()
                .allMatch(v -> v.getPlate() != null && !v.getPlate().isBlank());
    }

    public boolean anyVehicleParked() {
        return repository.getAllVehicles().stream()
                .anyMatch(Vehicle::isParked);
    }

    public boolean noneParkedTooLong(long maxHours) {
        return repository.getAllVehicles().stream()
                .filter(Vehicle::isParked)
                .noneMatch(v -> Duration.between(v.getEntryTime(), LocalDateTime.now())
                                        .toHours() > maxHours);
    }

    // ─── Collectors ──────────────────────────────────────────────────────────

    /** Collectors.groupingBy (Fundamentals) */
    public Map<String, List<Vehicle>> groupVehiclesByType() {
        return repository.getAllVehicles().stream()
                .collect(Collectors.groupingBy(Vehicle::getType));
    }

    /** Collectors.partitioningBy (Fundamentals) */
    public Map<Boolean, List<Vehicle>> partitionVehiclesByParkingStatus() {
        return repository.getAllVehicles().stream()
                .collect(Collectors.partitioningBy(Vehicle::isParked));
    }

    /** Collectors.toMap – plate → vehicle (Fundamentals) */
    public Map<String, Vehicle> getVehicleMap() {
        return repository.getAllVehicles().stream()
                .collect(Collectors.toMap(Vehicle::getPlate, Function.identity()));
    }

    // ─── Statistics ──────────────────────────────────────────────────────────

    public Map<String, Object> getStatistics() {
        var vehicles       = repository.getAllVehicles();
        var parkedCount    = vehicles.stream().filter(Vehicle::isParked).count();
        var availableSpots = repository.getAllSpots().values().stream()
                .filter(s -> !s.isOccupied()).count();
        var totalRevenue   = repository.getTotalRevenue();

        return Map.of(
                "totalVehicles",  (long) vehicles.size(),
                "parkedVehicles", parkedCount,
                "availableSpots", availableSpots,
                "totalRevenue",   totalRevenue
        );
    }
}
