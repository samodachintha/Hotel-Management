package lk.stayease;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/** Application rules and in-memory ArrayList collections for the Swing interface. */
public final class HotelService {
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ArrayList<Room> rooms = new ArrayList<>();
    private final ArrayList<Reservation> reservations = new ArrayList<>();
    private final ArrayList<Guest> guests = new ArrayList<>();
    private final ArrayList<String> activityLog = new ArrayList<>();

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
        log("Application started with sample rooms, guests, and reservation.");
    }

    public ArrayList<Room> getRooms() { return new ArrayList<>(rooms); }
    public ArrayList<Reservation> getReservations() { return new ArrayList<>(reservations); }
    public ArrayList<Guest> getGuests() { return new ArrayList<>(guests); }
    public ArrayList<String> getActivityLog() { return new ArrayList<>(activityLog); }

    public Room addRoom(String number, RoomType type, int capacity) {
        return addRoom(number, type, capacity, type == null ? 0 : type.nightlyRate());
    }

    public Room addRoom(String number, RoomType type, int capacity, double nightlyRate) {
        if (findRoom(number) != null) throw new IllegalArgumentException("Room number already exists.");
        Room room = new Room(number, type, capacity, nightlyRate);
        rooms.add(room);
        log(String.format(java.util.Locale.ROOT, "Added room %s (%s, $%.2f/night).",
            room.getNumber(), room.getType().label(), room.getNightlyRate()));
        return room;
    }

    public void updateRoom(String number, RoomType type, int capacity) {
        Room room = findRequiredRoom(number);
        room.update(type, capacity);
        log("Updated room " + room.getNumber() + ".");
    }

    public void updateRoom(String number, RoomType type, int capacity, double nightlyRate) {
        Room room = findRequiredRoom(number);
        room.update(type, capacity, nightlyRate);
        log(String.format(java.util.Locale.ROOT, "Updated room %s ($%.2f/night).",
            room.getNumber(), room.getNightlyRate()));
    }

    public void updateRoomRate(String number, double nightlyRate) {
        Room room = findRequiredRoom(number);
        room.updateRate(nightlyRate);
        log(String.format(java.util.Locale.ROOT, "Changed rate for room %s to $%.2f/night.",
            room.getNumber(), room.getNightlyRate()));
    }

    public boolean toggleRoomActive(String number) {
        Room room = findRequiredRoom(number);
        if (room.isActive()) {
            if (hasActiveBookingsForRoom(room)) {
                throw new IllegalArgumentException("Cancel or check out active reservations before setting this room to maintenance.");
            }
            room.deactivate();
            log("Room " + room.getNumber() + " marked for maintenance.");
        } else {
            room.activate();
            log("Room " + room.getNumber() + " marked active.");
        }
        return room.isActive();
    }

    public void removeRoom(String number) {
        Room room = findRequiredRoom(number);
        if (hasActiveBookingsForRoom(room))
            throw new IllegalArgumentException("Cancel this room's active reservations before removing it.");
        rooms.remove(room);
        log("Removed room " + room.getNumber() + ".");
    }

    public Guest addGuest(String name, String email, String phone) {
        Guest existing = findGuestByEmail(email);
        if (existing != null) throw new IllegalArgumentException("A guest with this email already exists.");
        Guest guest = new Guest(name, email, phone);
        guests.add(guest);
        log("Registered guest " + guest.getName() + " (" + guest.getGuestId() + ").");
        return guest;
    }

    public void updateGuest(String guestId, String name, String email, String phone) {
        Guest guest = findGuestById(guestId);
        String trimmedEmail = email == null ? "" : email.trim();
        for (Guest other : guests) {
            if (other != guest && other.getEmail().equalsIgnoreCase(trimmedEmail)) {
                throw new IllegalArgumentException("Another guest already uses that email address.");
            }
        }
        guest.updateContact(name, email, phone);
        log("Updated guest " + guest.getName() + " (" + guest.getGuestId() + ").");
    }

    public void removeGuest(String guestId) {
        Guest guest = findGuestById(guestId);
        for (Reservation r : reservations) {
            if (r.getGuest() == guest && isBookingActive(r)) {
                throw new IllegalArgumentException("Cancel or check out this guest's active reservations before removing them.");
            }
        }
        guests.remove(guest);
        log("Removed guest " + guest.getName() + " (" + guest.getGuestId() + ").");
    }

    public Reservation createReservation(String roomNumber, String name, String email, String phone,
                                         LocalDate checkIn, LocalDate checkOut, int guestsCount) {
        Room room = findRequiredRoom(roomNumber);
        if (!room.isActive()) throw new IllegalArgumentException("That room is unavailable.");
        if (guestsCount < 1 || guestsCount > room.getCapacity())
            throw new IllegalArgumentException("Guest count exceeds room capacity.");
        ensureAvailable(room, checkIn, checkOut, null);
        Guest guest = findOrCreateGuest(name, email, phone);
        Reservation reservation = new Reservation(guest, room, checkIn, checkOut, guestsCount);
        reservations.add(reservation);
        log("Created reservation " + reservation.getId() + " for " + guest.getName() + " in room " + room.getNumber() + ".");
        return reservation;
    }

    public void updateReservation(String id, String roomNumber, String name, String email, String phone,
                                  LocalDate checkIn, LocalDate checkOut, int guestsCount) {
        Reservation current = findReservationById(id);
        if (current.getStatus() != Reservation.Status.CONFIRMED)
            throw new IllegalArgumentException("Only confirmed reservations can be edited.");
        Room room = findRequiredRoom(roomNumber);
        if (guestsCount < 1 || guestsCount > room.getCapacity())
            throw new IllegalArgumentException("Guest count exceeds room capacity.");
        ensureAvailable(room, checkIn, checkOut, current);
        Guest guest = findOrCreateGuest(name, email, phone);
        current.update(guest, room, checkIn, checkOut, guestsCount);
        log("Updated reservation " + current.getId() + ".");
    }

    public void cancelReservation(String id) {
        Reservation reservation = findReservationById(id);
        if (reservation.getStatus() != Reservation.Status.CONFIRMED)
            throw new IllegalArgumentException("Only confirmed reservations can be cancelled.");
        reservation.cancel();
        log("Cancelled reservation " + reservation.getId() + ".");
    }

    public void removeReservation(String id) {
        Reservation reservation = findReservationById(id);
        if (isBookingActive(reservation))
            throw new IllegalArgumentException("Cancel or check out active reservations before deleting.");
        reservations.remove(reservation);
        log("Deleted reservation " + reservation.getId() + ".");
    }

    public int clearCancelledReservations() {
        ArrayList<Reservation> toRemove = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getStatus() == Reservation.Status.CANCELLED) toRemove.add(r);
        }
        reservations.removeAll(toRemove);
        if (!toRemove.isEmpty()) log("Cleared " + toRemove.size() + " cancelled reservation(s).");
        return toRemove.size();
    }

    public void checkIn(String id) {
        Reservation reservation = findReservationById(id);
        reservation.checkIn();
        log("Checked in reservation " + reservation.getId() + " (" + reservation.getGuest().getName() + ").");
    }

    public void checkOut(String id) {
        Reservation reservation = findReservationById(id);
        reservation.checkOutGuest();
        log("Checked out reservation " + reservation.getId() + " (" + reservation.getGuest().getName() + ").");
    }

    public long countRooms() { return rooms.size(); }

    public long countActiveRooms() {
        long count = 0;
        for (Room r : rooms) if (r.isActive()) count++;
        return count;
    }

    public long countGuests() { return guests.size(); }

    public long countReservations(Reservation.Status status) {
        long count = 0;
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

    public ArrayList<Room> findAvailableRooms(LocalDate from, LocalDate to, int guestCount) {
        if (from == null || to == null || !to.isAfter(from))
            throw new IllegalArgumentException("Check-out must be after check-in.");
        ArrayList<Room> available = new ArrayList<>();
        for (Room r : rooms) {
            if (r.isActive() && r.getCapacity() >= guestCount && isRoomFree(r, from, to, null)) {
                available.add(r);
            }
        }
        return available;
    }

    public ArrayList<Reservation> getReservationsForRoom(String roomNumber) {
        Room room = findRequiredRoom(roomNumber);
        ArrayList<Reservation> list = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getRoom() == room) list.add(r);
        }
        return list;
    }

    public ArrayList<Reservation> getReservationsForGuest(String guestId) {
        Guest guest = findGuestById(guestId);
        ArrayList<Reservation> list = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getGuest() == guest) list.add(r);
        }
        return list;
    }

    public ArrayList<Reservation> getTodaysCheckIns() {
        LocalDate today = LocalDate.now();
        ArrayList<Reservation> due = new ArrayList<>();
        for (Reservation r : reservations) {
            if (r.getStatus() == Reservation.Status.CONFIRMED && r.getCheckIn().equals(today)) {
                due.add(r);
            }
        }
        return due;
    }

    public Room findRequiredRoom(String number) {
        Room room = findRoom(number);
        if (room == null) throw new IllegalArgumentException("Room not found.");
        return room;
    }

    public Guest findGuestById(String guestId) {
        if (guestId != null) {
            for (Guest g : guests) {
                if (g.getGuestId().equalsIgnoreCase(guestId.trim())) return g;
            }
        }
        throw new IllegalArgumentException("Guest not found.");
    }

    public Reservation findReservationById(String id) {
        if (id != null) {
            for (Reservation r : reservations) {
                if (r.getId().equalsIgnoreCase(id.trim())) return r;
            }
        }
        throw new IllegalArgumentException("Reservation not found.");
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

    private Guest findGuestByEmail(String email) {
        if (email == null) return null;
        String target = email.trim();
        for (Guest g : guests) {
            if (g.getEmail().equalsIgnoreCase(target)) return g;
        }
        return null;
    }

    private boolean hasActiveBookingsForRoom(Room room) {
        for (Reservation r : reservations) {
            if (r.getRoom() == room && isBookingActive(r)) return true;
        }
        return false;
    }

    private static boolean isBookingActive(Reservation r) {
        return r.getStatus() == Reservation.Status.CONFIRMED || r.getStatus() == Reservation.Status.CHECKED_IN;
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
        if (from == null || to == null || !to.isAfter(from))
            throw new IllegalArgumentException("Check-out must be after check-in.");
        if (!isRoomFree(room, from, to, except))
            throw new IllegalArgumentException("That room is already reserved for part of these dates.");
    }

    private Room findRoom(String number) {
        if (number == null) return null;
        String target = number.trim();
        for (Room r : rooms) {
            if (r.getNumber().equalsIgnoreCase(target)) return r;
        }
        return null;
    }

    private void log(String entry) {
        activityLog.add("[" + LocalTime.now().format(LOG_TIME) + "] " + entry);
    }
}
