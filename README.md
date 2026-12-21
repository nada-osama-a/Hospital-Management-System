# Smart Hospital Management System (CareFlow)

CareFlow is a Java desktop application that manages the day-to-day operations of a hospital in one place: staff accounts, patients, appointments, the live waiting queue, consultations, pharmacy, billing, and a summary dashboard.

It is a university Java OOP group project, built by four members with a layered architecture and a deliberate use of design patterns and SOLID principles.

## Features

- **Authentication and users:** role-based login, user management
- **Doctors and departments:** doctor profiles, department assignment, working schedules
- **Patients:** patient directory with stackable search filters
- **Appointments:** booking into fixed-length slots, doctor schedule view, full status lifecycle
- **Live queue:** real-time patient queue with pluggable ordering
- **Consultations:** record visits and outcomes
- **Pharmacy:** medicine stock and dispensing
- **Billing:** invoices and payments
- **Dashboard:** hospital-wide overview


## Architecture

The project uses a layered architecture. Each layer depends only on the layer below it.

```
gui  ->  service  ->  repository  ->  model
          \                              ^
           +------ exception, util -------+
```

```
src/
├── model/       # Domain entities (Patient, Appointment, Doctor, ...)
├── repository/  # Persistence, generic FileRepository<T>
├── service/     # Business rules (PatientService, AppointmentService, ...)
├── gui/         # Screens and UI components
├── exception/   # Custom exception types
└── util/        # Shared helpers
```

## Design Patterns

| Pattern   | Where it is used | Why |
|---------  |------------------|-----|
| Factory   | `FileRepository` creation | One generic repository, created per entity type |
| State     | Appointment lifecycle | Each status is its own class, so invalid transitions are rejected by the state itself |
| Decorator | Patient search filters | Filters stack without a combinatorial explosion of search methods |
| Observer   Live queue | Screens update when the queue changes |
| Strategy  | Queue ordering, billing | Swap algorithms without touching callers |
| Facade    | Consultations | One simple entry point over several services |
| Composite | Pharmacy / billing items | Treat single items and groups uniformly |
| Proxy     | Dashboard / billing access | Control or defer access to a heavier object |

## Appointment Lifecycle

```
BOOKED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
   |
   +-> CANCELLED
   +-> NO_SHOW
```

Doctor availability comes from `WorkSchedule(Set<DayOfWeek> workingDays, LocalTime startTime, LocalTime endTime)`. Bookings outside working hours or overlapping an existing slot are rejected.

## Getting Started

### Requirements

- JDK 17 or newer
- Apache Ant

### Build and run

```bash
git clone < https://github.com/nada-osama-a/Hospital-Management-System >
cd <Hospital-Management-System>

ant clean build   # compile
ant run           # launch the application
ant test          # run unit tests
```

> Adjust the target names if your `build.xml` differs.

## Testing

Unit tests cover the service layer and the state transitions. Each member tests their own module.

## Documentation

- UML class diagrams per module
- State diagram (appointment lifecycle)
- Sequence diagrams (key flows such as booking an appointment)
- Report section on SOLID principles
