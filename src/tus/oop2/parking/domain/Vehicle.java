package tus.oop2.parking.domain;

import java.time.LocalDateTime;
import java.util.Objects;

// SEALED CLASS (Fundamentals) – only Car, Motorcycle, Truck can extend Vehicle
public abstract sealed class Vehicle permits Car, Motorcycle, Truck {

    private final String plate;
    private final String model;
    private LocalDateTime entryTime;
    private String currentTicketId;

    public Vehicle(String plate, String model) {
        // JEP 513 – Flexible Constructor Bodies: validation BEFORE delegation
        Objects.requireNonNull(plate, "Plate must not be null");
        Objects.requireNonNull(model, "Model must not be null");
        this.plate = plate.toUpperCase();
        this.model = model;
    }

    public String getPlate()             { return plate; }
    public String getModel()             { return model; }
    public LocalDateTime getEntryTime()  { return entryTime; }
    public String getCurrentTicketId()   { return currentTicketId; }

    public void setEntryTime(LocalDateTime entryTime)  { this.entryTime = entryTime; }
    public void setCurrentTicketId(String ticketId)    { this.currentTicketId = ticketId; }

    public boolean isParked() { return entryTime != null; }

    public abstract String getType();
    public abstract double calculateFee(long hours);

    /**
     * SWITCH EXPRESSION + PATTERN MATCHING (Fundamentals)
     * Uses sealed hierarchy guarded patterns for descriptive output.
     */
    public static String describeVehicle(Vehicle v) {
        return switch (v) {
            case Car c        -> "Car        [" + c.getPlate() + "] " + c.getModel()
                                 + " | rate: $1.50/hr";
            case Motorcycle m -> "Motorcycle [" + m.getPlate() + "] " + m.getModel()
                                 + " | rate: $0.50/hr";
            case Truck t when t.getCargoCapacity() > 15 ->
                                 "Heavy Truck [" + t.getPlate() + "] " + t.getModel()
                                 + " | cargo: " + t.getCargoCapacity() + "t (+surcharge)";
            case Truck t      -> "Truck      [" + t.getPlate() + "] " + t.getModel()
                                 + " | cargo: " + t.getCargoCapacity() + "t";
        };
    }

    /** SWITCH EXPRESSION (Fundamentals) – returns daily rate label. */
    public String dailyRateLabel() {
        return switch (getType()) {
            case "Car"        -> "Standard   ($2.00 base + $1.50/hr)";
            case "Motorcycle" -> "Economy    ($1.00 base + $0.50/hr)";
            case "Truck"      -> "Commercial ($5.00 base + $3.00/hr)";
            default           -> "Unknown rate";
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle vehicle)) return false;
        return Objects.equals(plate, vehicle.plate);
    }

    @Override
    public int hashCode() { return Objects.hash(plate); }

    @Override
    public String toString() {
        return getType() + "[" + plate + " / " + model + "]";
    }
}
