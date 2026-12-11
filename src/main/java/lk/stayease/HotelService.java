package lk.stayease;

import java.time.LocalDate;
import java.util.ArrayList;

/** Stores hotel rooms, guests, and reservations in ArrayLists. */
public final class HotelService {
    private final ArrayList<Room> rooms = new ArrayList<>();
    private final ArrayList<Guest> guests = new ArrayList<>();
    private final ArrayList<Reservation> reservations = new ArrayList<>();

    public HotelService() {
        rooms.add(new Room("101", new StandardRoomType(), 2));
        rooms.add(new Room("102", new StandardRoomType(), 2));
        rooms.add(new Room("201", new DeluxeRoomType(), 3));
        rooms.add(new Room("301", new SuiteRoomType(), 5));

        Guest sampleGuest = new Guest("Nimal Perera", "nimal@example.com", "077-555-0101");
        guests.add(sampleGuest);
        guests.add(new Guest("Ayesha Fernando", "ayesha@example.com", "071-555-0142"));
        reservations.add(new Reservation(sampleGuest, rooms.get(1),
            LocalDate.now(), LocalDate.now().plusDays(2), 2));
    }

    public ArrayList<Room> getRooms() { return new ArrayList<>(rooms); }
    public ArrayList<Guest> getGuests() { return new ArrayList<>(guests); }
    public ArrayList<Reservation> getReservations() { return new ArrayList<>(reservations); }

    // --- Room operations ---

    public Room addRoom(String number, RoomType type, int capacity, double nightlyRate) {
        if (findRoom(number) != null) throw new IllegalArgumentException("Room number already exists.");
        Room room = new Room(number, type, capacity, nightlyRate);
        rooms.add(room);
        return room;
    }

    public void updateRoom(String number, RoomType type, int capacity, double nightlyRate) {
        Room room = findRoomByNumber(number);
        room.update(type, capacity, nightlyRate);
    }

    public void updateRoomRate(String number, double nightlyRate) {
        Room room = findRoomByNumber(number);
        room.updateRate(nightlyRate);
    }

    public void toggleRoomActive(String number) {
        Room room = findRoomByNumber(number);
        if (room.isActive()) {
            if (hasActiveBookingForRoom(room)) {
                throw new IllegalArgumentException("Cancel or check out active reservations before changing status.");
            }
            room.deactivate();
        } else {
            room.activate();
        }
    }

    public void removeRoom(String number) {
        Room room = findRoomByNumber(number);
        if (hasActiveBookingForRoom(room)) {
            throw new IllegalArgumentException("Cancel this room's active reservations before removing it.");
        }
        rooms.remove(room);
    }

    public ArrayList<Room> findAvailableRooms(LocalDate from, LocalDate to, int guestCount) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException("Check-out must be after check-in.");
        }
        ArrayList<Room> available = new ArrayList<>();
        for (Room room : rooms) {
            if (room.isActive() && room.getCapacity() >= guestCount && isRoomFree(room, from, to, null)) {
                available.add(room);
            }
        }
        return available;
    }

    public Room findRoomByNumber(String number) {
        Room room = findRoom(number);
        if (room == null) throw new IllegalArgumentException("Room not found.");
        return room;
    }

    // --- Guest operations ---

    public Guest addGuest(String name, String email, String phone) {
        if (findGuestByEmail(email) != null) {
            throw new IllegalArgumentException("A guest with this email already exists.");
        }
        Guest guest = new Guest(name, email, phone);
        guests.add(guest);
        return guest;
    }

    public void updateGuest(String guestId, String name, String email, String phone) {
        Guest guest = findGuestById(guestId);
        String targetEmail = email == null ? "" : email.trim();
        for (Guest other : guests) {
            if (other != guest && other.getEmail().equalsIgnoreCase(targetEmail)) {
                throw new IllegalArgumentException("Another guest already uses that email.");
            }
        }
        guest.updateContact(name, email, phone);
    }

    public void removeGuest(String guestId) {
        Guest guest = findGuestById(guestId);
        for (Reservation r : reservations) {
            if (r.getGuest() == guest && isBookingActive(r)) {
                throw new IllegalArgumentException("Cancel or check out this guest's active reservations first.");
            }
        }
        guests.remove(guest);
    }

    public ArrayList<Guest> searchGuests(String keyword) {
        String term = keyword == null ? "" : keyword.trim().toLowerCase();
        ArrayList<Guest> matches = new ArrayList<>();
        for (Guest g : guests) {
            if (term.isEmpty()
                || g.getName().toLowerCase().contains(term)
                || g.getEmail().toLowerCase().contains(term)
                || g.getPhone().toLowerCase().contains(term)) {
                matches.add(g);
            }
        }
        return matches;
    }

    public Guest findGuestById(String guestId) {
        if (guestId != null) {
            for (Guest g : guests) {
                if (g.getGuestId().equalsIgnoreCase(guestId.trim())) return g;
            }
        }
        throw new IllegalArgumentException("Guest not found.");
    }

    // --- Reservation operations ---

    public Reservation createReservation(String roomNumber, String name, String email, String phone,
                                         LocalDate checkIn, LocalDate checkOut, int guestCount) {
        Room room = findRoomByNumber(roomNumber);
        if (!room.isActive()) throw new IllegalArgumentException("That room is unavailable.");
        if (guestCount < 1 || guestCount > room.getCapacity()) {
            throw new IllegalArgumentException("Guest count exceeds room capacity.");
        }
        ensureAvailable(room, checkIn, checkOut, null);
        Guest guest = findOrCreateGuest(name, email, phone);
        Reservation reservation = new Reservation(guest, room, checkIn, checkOut, guestCount);
        reservations.add(reservation);
        return reservation;
    }

    public void updateReservation(String id, String roomNumber, String name, String email, String phone,
                                  LocalDate checkIn, LocalDate checkOut, int guestCount) {
        Reservation current = findReservationById(id);
        if (current.getStatus() != Reservation.Status.CONFIRMED) {
            throw new IllegalArgumentException("Only confirmed reservations can be edited.");
        }
        Room room = findRoomByNumber(roomNumber);
        if (guestCount < 1 || guestCount > room.getCapacity()) {
            throw new IllegalArgumentException("Guest count exceeds room capacity.");
        }
        ensureAvailable(room, checkIn, checkOut, current);
        Guest guest = findOrCreateGuest(name, email, phone);
        current.update(guest, room, checkIn, checkOut, guestCount);
    }

    public void checkIn(String id) {
        findReservationById(id).checkIn();
    }

    public void checkOut(String id) {
        findReservationById(id).checkOutGuest();
    }

    public void cancelReservation(String id) {
        Reservation reservation = findReservationById(id);
        if (reservation.getStatus() != Reservation.Status.CONFIRMED) {
            throw new IllegalArgumentException("Only confirmed reservations can be cancelled.");
        }
        reservation.cancel();
    }

    public ArrayList<Reservation> searchReservations(String keyword, String statusFilter) {
        String term = keyword == null ? "" : keyword.trim().toLowerCase();
        ArrayList<Reservation> matches = new ArrayList<>();
        for (Reservation r : reservations) {
            boolean matchesText = term.isEmpty()
                || r.getId().toLowerCase().contains(term)
                || r.getGuest().getName().toLowerCase().contains(term)
                || r.getRoom().getNumber().toLowerCase().contains(term);
            boolean matchesStatus = statusFilter == null
                || "All".equals(statusFilter)
                || r.getStatus().name().equals(statusFilter);
            if (matchesText && matchesStatus) matches.add(r);
        }
        return matches;
    }

    public Reservation findReservationById(String id) {
        if (id != null) {
            for (Reservation r : reservations) {
                if (r.getId().equalsIgnoreCase(id.trim())) return r;
            }
        }
        throw new IllegalArgumentException("Reservation not found.");
    }

    // --- Dashboard counts ---

    public int countRooms() { return rooms.size(); }

    public int countActiveRooms() {
        int count = 0;
        for (Room r : rooms) if (r.isActive()) count++;
        return count;
    }

    public int countGuests() { return guests.size(); }

    public int countReservations(Reservation.Status status) {
        int count = 0;
        for (Reservation r : reservations) if (r.getStatus() == status) count++;
        return count;
    }

    public double calculateTotalRevenue() {
        double total = 0.0;
        for (Reservation r : reservations) {
            if (r.getStatus() != Reservation.Status.CANCELLED) total += r.getTotal();
        }
        return total;
    }

    // --- Private helpers ---

    private Room findRoom(String number) {
        if (number == null) return null;
        String target = number.trim();
        for (Room r : rooms) {
            if (r.getNumber().equalsIgnoreCase(target)) return r;
        }
        return null;
    }

    private Guest findGuestByEmail(String email) {
        if (email == null) return null;
        String target = email.trim();
        for (Guest g : guests) {
            if (g.getEmail().equalsIgnoreCase(target)) return g;
        }
        return null;
    }

    private Guest findOrCreateGuest(String name, String email, String phone) {
        Guest existing = findGuestByEmail(email);
        if (existing != null) {
            existing.updateContact(name, email, phone);
            return existing;
        }
        Guest created = new Guest(name, email, phone);
        guests.add(created);
        return created;
    }

    private boolean hasActiveBookingForRoom(Room room) {
        for (Reservation r : reservations) {
            if (r.getRoom() == room && isBookingActive(r)) return true;
        }
        return false;
    }

    private boolean isRoomFree(Room room, LocalDate from, LocalDate to, Reservation except) {
        for (Reservation r : reservations) {
            if (r != except && r.getRoom() == room && isBookingActive(r) && r.overlaps(from, to)) {
                return false;
            }
        }
        return true;
    }

    private void ensureAvailable(Room room, LocalDate from, LocalDate to, Reservation except) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException("Check-out must be after check-in.");
        }
        if (!isRoomFree(room, from, to, except)) {
            throw new IllegalArgumentException("That room is already reserved for part of these dates.");
        }
    }

    private static boolean isBookingActive(Reservation r) {
        return r.getStatus() == Reservation.Status.CONFIRMED || r.getStatus() == Reservation.Status.CHECKED_IN;
    }
}
