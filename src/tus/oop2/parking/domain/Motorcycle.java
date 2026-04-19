package tus.oop2.parking.domain;

public final class Motorcycle extends Vehicle {

    public Motorcycle(String plate, String model) {
        super(plate, model);
    }

    @Override
    public String getType() { return "Motorcycle"; }

    @Override
    public double calculateFee(long hours) {
        return hours <= 2 ? 1.0 : 1.0 + (hours - 2) * 0.5;
    }
}
