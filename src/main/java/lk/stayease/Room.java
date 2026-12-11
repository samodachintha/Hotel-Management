package lk.stayease;

public final class Room {
    private final String number;
    private RoomType type;
    private int capacity;
    private double nightlyRate;
    private boolean active = true;

    public Room(String number, RoomType type, int capacity) {
        this(number, type, capacity, type == null ? 0 : type.nightlyRate());
    }

    public Room(String number, RoomType type, int capacity, double nightlyRate) {
        if (number == null || number.isBlank()) throw new IllegalArgumentException("Room number is required.");
        this.number = number.trim();
        update(type, capacity, nightlyRate);
    }

    public void update(RoomType type, int capacity) {
        double nextRate = (this.type != null && type != null && this.type.label().equals(type.label()))
            ? this.nightlyRate
            : (type == null ? 0 : type.nightlyRate());
        update(type, capacity, nextRate);
    }

    public void update(RoomType type, int capacity, double nightlyRate) {
        if (type == null) throw new IllegalArgumentException("Choose a room type.");
        if (capacity < 1 || capacity > 10) throw new IllegalArgumentException("Capacity must be between 1 and 10.");
        validateRate(nightlyRate);
        this.type = type;
        this.capacity = capacity;
        this.nightlyRate = nightlyRate;
    }

    public void updateRate(double nightlyRate) {
        validateRate(nightlyRate);
        this.nightlyRate = nightlyRate;
    }

    private static void validateRate(double nightlyRate) {
        if (Double.isNaN(nightlyRate) || Double.isInfinite(nightlyRate) || nightlyRate <= 0) {
            throw new IllegalArgumentException("Rate per night must be greater than 0.");
        }
    }

    public String getNumber() { return number; }
    public RoomType getType() { return type; }
    public int getCapacity() { return capacity; }
    public boolean isActive() { return active; }
    public void activate() { active = true; }
    public void deactivate() { active = false; }
    public double getNightlyRate() { return nightlyRate; }
    public String toString() { return "Room " + number + " (" + type.label() + ")"; }
}
