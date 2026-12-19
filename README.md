# Slotwise

Slotwise is an appointment-booking application being developed with Java 17, Spring Boot, Spring Security, JWT authentication, Spring Data JPA and MySQL.

The existing username/password authentication and short-lived JWT access-token flow are retained as the foundation. The URL-shortener, Stripe subscription, billing-tier and refresh-token features have been removed.

Appointment domain models, provider/customer/admin roles, booking APIs, frontend workflows and automated tests will be introduced in the following implementation steps.

## Run locally

Configure the MySQL connection and a Base64-encoded JWT secret using the environment variables below, then run `./mvnw spring-boot:run`.

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
