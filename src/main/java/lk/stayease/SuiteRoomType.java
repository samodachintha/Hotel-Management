package lk.stayease;

public final class SuiteRoomType implements RoomType {
    public String label() {
        return "Suite";
    }

    public double nightlyRate() {
        return 350.00;
    }

    public String toString() {
        return label();
    }
}
