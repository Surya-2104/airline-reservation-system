# Airline Reservation System

A desktop Airline Reservation System implemented in **Java Swing** with an **SQLite** database. This repository is a fresh implementation based on the functional requirements in the accompanying project report.

## Features

- Customer registration and login
- Flight enquiry by origin and destination
- Flight listing with schedule, fare and available seats
- Ticket booking with seat availability validation
- Booking reference generation
- Payment-method selection recorded in demo mode
- Customer booking history
- Ticket cancellation and seat restoration
- Automatic database and sample-flight initialization

## Technology

- Java 17
- Java Swing (desktop user interface)
- SQLite
- JDBC
- Maven

## Requirements

Install:
1. JDK 17 or later
2. Apache Maven 3.8 or later

Check installation:

```bash
java -version
mvn -version
```

## Run the application

Open a terminal in the project folder and run:

```bash
mvn clean compile
mvn exec:java
```

The first run creates `airline_reservation.db` in the project directory and inserts sample flights. The database file is generated locally and is intentionally excluded from Git.

## How to use

1. Choose **Create account** and register with your name, email and a password.
2. Log in with the registered email and password.
3. Search flights by entering an origin and destination. Leave either field blank to broaden the search.
4. Select a flight, choose the number of seats and a demo payment option.
5. Save the booking reference shown after confirmation.
6. Open **My Bookings** to view reservations.
7. Use **Cancel Ticket** and your booking reference to cancel an active reservation.

## Demo data and limitations

- The included flight schedule is sample data for demonstration, not live airline inventory.
- Payment options are simulated. No real payment is processed.
- Do not enter real card numbers, PINs or banking credentials. The application does not collect them.
- The sample flight dates are illustrative. Update the seed data in `AirlineReservationApp.java` for a demonstration date you prefer.
- This implementation uses SQLite instead of the Oracle 8i/J2EE technologies described in the original report, so it is a modernized implementation rather than the original source code.

## Project structure

```text
airline-reservation-system/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/
    │   ├── java/com/surya/airline/
    │   │   └── AirlineReservationApp.java
    │   └── resources/
    │       └── schema.sql
```

## Database tables

- `users` — customer registration and login details
- `flights` — flight schedule, seat inventory and fare
- `bookings` — reservation reference, seats, amount and status
- `payments` — demo payment method and transaction status

## Future enhancements

- Administrator login and flight management
- Search by travel date
- Seat selection
- PDF ticket generation
- Email confirmation
- Integration with a legitimate payment gateway

## Author

Surya D

## License

This project is provided for academic and learning purposes.
