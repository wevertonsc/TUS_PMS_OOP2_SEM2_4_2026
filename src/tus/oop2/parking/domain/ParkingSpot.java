package tus.oop2.parking.domain;

public class ParkingSpot {
    private final int number;
    private boolean occupied;
    private String currentTicketId;

    public ParkingSpot(int number) {
        this.number = number;
        this.occupied = false;
    }

    public int getNumber() { return number; }
    public boolean isOccupied() { return occupied; }
    public String getCurrentTicketId() { return currentTicketId; }

    public void occupy(String ticketId) {
        this.occupied = true;
        this.currentTicketId = ticketId;
    }

    public void vacate() {
        this.occupied = false;
        this.currentTicketId = null;
    }
}