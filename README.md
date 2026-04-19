# Parking Management System (PMS)
![PMS_System_Architecture.png](uml/PMS_System_Architecture.png)
## Description

Parking Management System (PMS) is a 100% Java-based console application developed for the Object Oriented Programming II course assessment. The system allows operators to manage vehicle registration, parking space assignment, tariff calculation, event tracking, and report generation through an interactive command-line interface.

The project demonstrates modern Java features including sealed classes, records, pattern matching, lambda expressions, Stream API, concurrency (ExecutorService), NIO2 file I/O, internationalization (ResourceBundle), and Java 25 features such as Scoped Values and Stream Gatherers.

---

## Technology Stack

- Java 25 (with preview features enabled for Gatherers API)
- Maven (build automation)
- JUnit (testing framework)

---

## Main Features

### Vehicle Management
- Register, park, and remove vehicles of three types: Car, Motorcycle, and Truck
- Automatic license plate normalization to uppercase
- Tariff calculation based on duration and cargo hazard level (for Trucks)

### Vacancy Control
- 50 parking spaces managed as ParkingSpot entities
- Automatic space allocation upon parking and release upon exiting
- Thread-safe management using ConcurrentHashMap

### Ticket Management
- ParkingTicket implemented as a Java Record with validation
- UUID-based ticket identification
- Entry time captured with LocalDateTime; duration calculated via Duration API

### Stream API Operations
- Intermediate: filter(), map(), distinct(), limit(), sorted()
- Terminal: min(), max(), count(), findFirst(), allMatch(), anyMatch(), noneMatch(), forEach(), collect()
- Collectors: groupingBy(), partitioningBy(), toMap()

### Concurrent Processing
- ExecutorService with a pool of 5 fixed threads
- Callable tasks for concurrent batch parking and removal requests
- Future.get() for retrieving results; graceful shutdown with awaitTermination()

### Reports and NIO2
- Reports generated as .txt files using Files.writeString()
- Directory listing with Files.walk() and BasicFileAttributes
- Report reading with Files.readString()

### Internationalization
- ResourceBundle loads messages.properties (English) or messages_pt_BR.properties (Brazilian Portuguese)
- All menu labels, prompts, and status messages are locale-sensitive

### Java 25 Features
- Scoped Values for immutable operator context propagation
- Stream Gatherers (windowFixed equivalent) for batch event processing

---

## Project Structure
![Project_Structure.png](uml/Project_Structure.png)