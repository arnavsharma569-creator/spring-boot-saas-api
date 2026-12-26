# Slotwise

An appointment booking app. Customers book time slots, providers manage services and weekly hours, and an admin approves new providers.

**Stack:** Java 17, Spring Boot, Spring Security (JWT), Spring Data JPA, MySQL, HTML, CSS and JavaScript.

## Features

- Sign up and log in with role-based access (customer, provider, admin)
- Provider applications with admin approval
- Create, edit and deactivate services; edit weekly availability
- Slot generation based on service duration, with no duplicate start times
- Availability changes update future slots and are rejected if they would strand a confirmed booking
- Row locking to stop double bookings for providers and customers
- Cancellation that keeps booking history

## Run locally

Create a MySQL database, then set:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/authsystem'
export SPRING_DATASOURCE_USERNAME='root'
export SPRING_DATASOURCE_PASSWORD='your-password'
export JWT_SECRET="$(openssl rand -base64 32)"
./mvnw spring-boot:run
```

Open http://localhost:8080.

## Demo data

Set these before starting. Demo users include `Olivia Chen` (provider) and `Ethan Brooks` (customer).

```bash
export SLOTWISE_SEED_DEMO=true
export SLOTWISE_DEMO_PASSWORD='choose-one'
# optional admin account: admin@slotwise.com
export SLOTWISE_SEED_ENABLED=true
export SLOTWISE_SEED_ADMIN_PASSWORD='choose-one'
```

Each start tops up slots for the next 21 days.

## Tests

tests done with JUnit and Mockito.
