package tus.oop2.parking.domain;

public final class Truck extends Vehicle {

    private final double cargoCapacity; // tons
    private final String hazardLevel;   // "NONE", "LOW", "HIGH"

    public Truck(String plate, String model, double cargoCapacity) {
        super(plate, model);
        this.cargoCapacity = cargoCapacity;
        // SWITCH EXPRESSION (Fundamentals) – guard conditions via ternary chain
        // Note: switch on primitive int with 'when' guard is Java 21+ preview only;
        // using conditional expression here for Java 21 compatibility.
        this.hazardLevel = cargoCapacity <= 4.0  ? "NONE"
                         : cargoCapacity <= 15.0 ? "LOW"
                         : "HIGH";
    }

    public double getCargoCapacity() { return cargoCapacity; }
    public String getHazardLevel()   { return hazardLevel; }

    @Override
    public String getType() { return "Truck"; }

    @Override
    public double calculateFee(long hours) {
        // SWITCH EXPRESSION (Fundamentals)
        double surcharge = switch (hazardLevel) {
            case "HIGH" -> 2.0;
            case "LOW"  -> 1.0;
            default     -> 0.0;
        };
        return 5.0 + (hours * 3.0) + surcharge;
    }
}
