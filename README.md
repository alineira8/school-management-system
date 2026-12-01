# School Management System (Backend)

Spring Boot REST API for managing a school: students, attendance, grades,
fees and payments, timetables and announcements, with role-based access
(Admin, Teacher, Student, Parent, Accountant).

## Stack
Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, PostgreSQL

## Run locally
1. Install PostgreSQL and create a database named `school_db`.
2. Run `db/school_schema.sql` in it.
3. Copy `src/main/resources/local.properties.example` to `local.properties` and fill in your values.
4. Start `DemoApplication`.
5. Open http://localhost:8080/swagger-ui/index.html
