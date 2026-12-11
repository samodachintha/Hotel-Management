package lk.stayease;

public final class DeluxeRoomType implements RoomType {
    public String label() { return "Deluxe"; }
    public double nightlyRate() { return 200.00; }
    public String toString() { return label(); }
}
