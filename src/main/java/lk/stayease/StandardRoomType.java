package lk.stayease;

public final class StandardRoomType implements RoomType {
    public String label() { return "Standard"; }
    public double nightlyRate() { return 120.00; }
    public String toString() { return label(); }
}
