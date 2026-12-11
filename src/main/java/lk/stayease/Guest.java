package lk.stayease;

import java.util.UUID;

public final class Guest extends Person {
    private final String guestId;

    public Guest(String name, String email, String phone) {
        this(UUID.randomUUID().toString().substring(0, 8).toUpperCase(), name, email, phone);
    }

    Guest(String guestId, String name, String email, String phone) {
        super(name, email, phone);
        this.guestId = guestId;
    }

    public String getGuestId() { return guestId; }

    @Override
    public String toString() { return getName() + " (" + guestId + ")"; }
}
