# StayEase Hotel Management System

StayEase is a small standalone Java Swing application for managing hotel rooms and guest reservations. It runs without a database; sample rooms and changes are kept in memory while the app is open.

## Run

Requirements: JDK 17 or newer and Maven 3.9 or newer.

From this project folder, build and launch the app:

```sh
mvn clean package
java -jar target/hotel-management-system-1.0.0.jar
```

## Features

- Add, edit, and remove rooms
- Create, edit, and cancel reservations
- Search reservations and filter by status
- Check guests in and out
- Find available rooms for dates and guest count
- Calculate stay length and total price
- Export reservations to CSV
- Validate guest details, dates, room capacity, and overlapping reservations

## Object-oriented design

- `Person` is an abstract class with shared guest details; `Guest` extends it.
- `RoomType` defines the room label and nightly rate. Standard, Deluxe, and Suite classes implement different rates.
- `Room` and `Reservation` encapsulate their data and validate state changes.
- `HotelService` manages in-memory rooms and reservations and applies booking rules.
- `Main` builds the Swing interface and sends user actions to `HotelService`.

## Class relationships

```mermaid
classDiagram
    Person <|-- Guest
    RoomType <|.. StandardRoomType
    RoomType <|.. DeluxeRoomType
    RoomType <|.. SuiteRoomType
    HotelService o-- Room
    HotelService o-- Reservation
    Reservation --> Guest
    Reservation --> Room
```

Records reset when the application closes because the app uses in-memory data only.
