package tus.oop2.parking.domain;

import java.time.LocalDateTime;

/**
 * SEALED INTERFACE (Fundamentals)
 * Models domain events. Pattern matching on instances is demonstrated
 * in ReportService and Main.
 */
public sealed interface VehicleEvent
        permits VehicleEvent.VehicleRegistered,
                VehicleEvent.VehicleParked,
                VehicleEvent.VehicleDeparted {

    LocalDateTime occurredAt();

    /** RECORD implementing sealed interface */
    record VehicleRegistered(String plate, String vehicleType, LocalDateTime occurredAt)
            implements VehicleEvent {}

    record VehicleParked(String plate, String ticketId, int spotNumber, LocalDateTime occurredAt)
            implements VehicleEvent {}

    record VehicleDeparted(String plate, String ticketId, double fee, LocalDateTime occurredAt)
            implements VehicleEvent {}

    /** SWITCH EXPRESSION + PATTERN MATCHING on sealed interface */
    static String describe(VehicleEvent event) {
        return switch (event) {
            case VehicleRegistered r ->
                    "[REGISTER] " + r.plate() + " (" + r.vehicleType() + ") at " + r.occurredAt();
            case VehicleParked p ->
                    "[PARK    ] " + p.plate() + " → spot " + p.spotNumber()
                    + " ticket:" + p.ticketId() + " at " + p.occurredAt();
            case VehicleDeparted d ->
                    "[DEPART  ] " + d.plate() + " fee: $" + String.format("%.2f", d.fee())
                    + " ticket:" + d.ticketId() + " at " + d.occurredAt();
        };
    }
}
