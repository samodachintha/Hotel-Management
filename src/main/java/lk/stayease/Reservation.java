package lk.stayease;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public final class Reservation {
    public enum Status { CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED }
    private final String id;
    private Guest guest;
    private Room room;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guestCount;
    private Status status = Status.CONFIRMED;

    public Reservation(Guest guest, Room room, LocalDate checkIn, LocalDate checkOut, int guestCount) {
        this(UUID.randomUUID().toString().substring(0, 8).toUpperCase(), guest, room, checkIn, checkOut, guestCount, Status.CONFIRMED);
    }

    Reservation(String id, Guest guest, Room room, LocalDate checkIn, LocalDate checkOut, int guestCount, Status status) {
        this.id = id;
        update(guest, room, checkIn, checkOut, guestCount);
        this.status = status;
    }

    public void update(Guest guest, Room room, LocalDate checkIn, LocalDate checkOut, int guestCount) {
        if (guest == null || room == null) throw new IllegalArgumentException("Guest and room are required.");
        if (!room.isActive()) throw new IllegalArgumentException("That room is unavailable.");
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn))
            throw new IllegalArgumentException("Check-out must be after check-in.");
        if (guestCount < 1 || guestCount > room.getCapacity())
            throw new IllegalArgumentException("Guest count exceeds room capacity.");
        this.guest = guest;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guestCount = guestCount;
        this.status = Status.CONFIRMED;
    }

    public String getId() { return id; }
    public Guest getGuest() { return guest; }
    public Room getRoom() { return room; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getGuestCount() { return guestCount; }
    public Status getStatus() { return status; }
    public long getNights() { return ChronoUnit.DAYS.between(checkIn, checkOut); }
    public double getTotal() { return getNights() * room.getNightlyRate(); }
    public boolean overlaps(LocalDate from, LocalDate to) { return checkIn.isBefore(to) && from.isBefore(checkOut); }
    public void cancel() { status = Status.CANCELLED; }
    public void checkIn() {
        if (status != Status.CONFIRMED) throw new IllegalArgumentException("Only confirmed reservations can check in.");
        status = Status.CHECKED_IN;
    }
    public void checkOutGuest() {
        if (status != Status.CHECKED_IN) throw new IllegalArgumentException("Guest must be checked in before check-out.");
        status = Status.CHECKED_OUT;
    }
}
