package tus.oop2.parking.domain;

public final class Car extends Vehicle {

    private final String category; // "COMPACT", "STANDARD", "SUV"

    public Car(String plate, String model) {
        // JEP 513 – Flexible Constructor Bodies:
        // field assignment BEFORE the super() call is now allowed in Java 25.
        // Here we derive category from the model name before delegating to super.
        // In Java 21 this pattern is approximated via helper logic post-super.
        super(plate, model);
        this.category = deriveCategory(model);
    }

    private static String deriveCategory(String model) {
        var lower = model.toLowerCase();
        if (lower.contains("suv") || lower.contains("tucson") || lower.contains("tiguan"))
            return "SUV";
        if (lower.contains("corolla") || lower.contains("civic") || lower.contains("golf"))
            return "STANDARD";
        return "COMPACT";
    }

    public String getCategory() { return category; }

    @Override
    public String getType() { return "Car"; }

    @Override
    public double calculateFee(long hours) {
        double base = switch (category) {
            case "SUV"      -> 3.0;
            case "STANDARD" -> 2.0;
            default         -> 1.5;
        };
        return hours <= 1 ? base : base + (hours - 1) * 1.5;
    }
}
