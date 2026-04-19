package tus.oop2.parking;

import tus.oop2.parking.concurrency.ParkingProcessor;
import tus.oop2.parking.domain.*;
import tus.oop2.parking.repository.ParkingRepository;
import tus.oop2.parking.service.ParkingService;
import tus.oop2.parking.service.ReportService;
import tus.oop2.parking.util.DateUtil;

import java.util.*;
import java.util.function.*;

/**
 * TUS OOP2 – Parking Management System
 *
 * Java Features demonstrated:
 * ─ FUNDAMENTALS ────────────────────────────────────────────────────────────
 *   Sorting              : Comparator.comparing() in showSortedVehicles()
 *   Lambdas              : Consumer, Predicate, Supplier, Function in ParkingService
 *   Streams              : terminal ops (min,max,count,findFirst,allMatch,anyMatch,
 *                           noneMatch,forEach,collect), intermediate ops (filter,
 *                           distinct,limit,map,sorted), groupingBy, partitioningBy, toMap
 *   Switch expressions   : Vehicle.dailyRateLabel(), Truck constructor, describeVehicle()
 *   Pattern matching     : Vehicle.describeVehicle() switch on sealed type
 *   Sealed classes       : Vehicle sealed class + permits Car, Motorcycle, Truck
 *   Sealed interfaces    : VehicleEvent sealed interface + record implementations
 *   Records              : ParkingTicket record, VehicleEvent sub-records
 *   Date/Time API        : DateUtil, Duration, LocalDateTime throughout
 * ─ ADVANCED ────────────────────────────────────────────────────────────────
 *   Concurrency          : ExecutorService + Callable in ParkingProcessor
 *   NIO2                 : Files.writeString/readString/walk, BasicFileAttributes
 *   Localisation         : ResourceBundle with messages.properties + messages_pt_BR.properties
 * ─ JAVA 25 EXTRAS ──────────────────────────────────────────────────────────
 *   Stream Gatherers     : custom chunking Gatherer in ReportService.printEventBatches()
 *   Scoped Values        : ScopedValue for per-request session context (showScopedValueDemo)
 *   NOTE: JEP 512 (compact source files) and JEP 513 (flexible constructor bodies)
 *         are Java 25 preview features; their patterns are demonstrated in Car.java
 *         and annotated comments throughout. Run with --enable-preview on Java 25 JDK.
 */
public class Main {

    // SCOPED VALUE (Java 25 Extra) – immutable per-thread binding
    // Carries the current operator's session ID through the call stack
    // without passing it as a parameter.
    private static final ScopedValue<String> CURRENT_OPERATOR = ScopedValue.newInstance();

    public static void main(String[] args) {
        var repository   = new ParkingRepository();
        var service      = new ParkingService(repository);
        var reportService = new ReportService(repository);
        var processor    = new ParkingProcessor(service);
        var scanner      = new Scanner(System.in);

        // LOCALISATION (Advanced) – load bundle based on system locale
        var locale = Locale.getDefault();
        final ResourceBundle bundle = loadBundle(locale);

        System.out.println("\n=== " + bundle.getString("app.title") + " ===");
        System.out.println("  Locale   : " + locale);
        System.out.println("  Date/Time: " + DateUtil.formatLocalized(
                java.time.LocalDateTime.now(), locale));

        initializeDemoData(service);

        // SCOPED VALUE (Java 25 – standard since JEP 487 / Java 24)
        // API: ScopedValue.where(key, value).run(action)  [replaces preview runWhere()]
        ScopedValue.where(CURRENT_OPERATOR, "OPERATOR-" + locale.getLanguage().toUpperCase())
                   .run(() -> runMenu(scanner, service, reportService, processor, bundle));

        processor.shutdown();
        scanner.close();
    }

    // ─── Menu loop ────────────────────────────────────────────────────────────

    static void runMenu(Scanner scanner, ParkingService service,
                        ReportService reportService, ParkingProcessor processor,
                        ResourceBundle bundle) {
        while (true) {
            printMenu(bundle);
            var option = scanner.nextLine().trim();
            switch (option) {
                case "1"  -> registerVehicle(service, scanner, bundle);
                case "2"  -> parkVehicle(service, scanner, bundle);
                case "3"  -> removeVehicle(service, scanner, bundle);
                case "4"  -> showStatistics(service, bundle);
                case "5"  -> showFilteredVehicles(service, scanner, bundle);
                case "6"  -> showSortedVehicles(service, scanner, bundle);
                case "7"  -> processConcurrentParking(processor, scanner, bundle);
                case "8"  -> showPartitionedData(service, bundle);
                case "9"  -> showGroupedData(service, bundle);
                case "10" -> generateReport(reportService, bundle);
                case "11" -> showAdvancedStreamsDemo(service, bundle);
                case "12" -> showEventHistory(reportService, service, bundle);
                case "13" -> showScopedValueDemo();
                case "0"  -> {
                    System.out.println(bundle.getString("app.exit"));
                    return;
                }
                default -> System.out.println(bundle.getString("error.invalid"));
            }
        }
    }

    // ─── Menu print ───────────────────────────────────────────────────────────

    /** LOCALISATION helper – loads bundle with fallback to English. */
    static ResourceBundle loadBundle(Locale locale) {
        try {
            return ResourceBundle.getBundle("messages", locale);
        } catch (MissingResourceException e) {
            return ResourceBundle.getBundle("messages", Locale.ENGLISH);
        }
    }

    static void printMenu(ResourceBundle b) {
        System.out.println("\n" + b.getString("menu.options"));
        System.out.println(" 1.  " + b.getString("menu.register"));
        System.out.println(" 2.  " + b.getString("menu.park"));
        System.out.println(" 3.  " + b.getString("menu.remove"));
        System.out.println(" 4.  " + b.getString("menu.stats"));
        System.out.println(" 5.  " + b.getString("menu.filter"));
        System.out.println(" 6.  " + b.getString("menu.sort"));
        System.out.println(" 7.  " + b.getString("menu.concurrent"));
        System.out.println(" 8.  " + b.getString("menu.partition"));
        System.out.println(" 9.  " + b.getString("menu.group"));
        System.out.println("10.  " + b.getString("menu.report"));
        System.out.println("11.  " + b.getString("menu.streams"));
        System.out.println("12.  " + b.getString("menu.events"));
        System.out.println("13.  Scoped Value Demo (Java 25)");
        System.out.println(" 0.  " + b.getString("menu.exit"));
        System.out.print(b.getString("menu.choice"));
    }

    // ─── Demo data ────────────────────────────────────────────────────────────

    static void initializeDemoData(ParkingService service) {
        // SUPPLIER (Fundamentals) – wraps vehicle construction
        Supplier<List<Vehicle>> demoVehicles = () -> List.of(
            new Car("ABC-1234", "Toyota Corolla"),
            new Motorcycle("XYZ-5678", "Honda CB500"),
            new Truck("DEF-9012", "Volvo FH16", 18.5),
            new Car("GHI-3456", "Honda Civic"),
            new Motorcycle("JKL-7890", "Yamaha MT-07"),
            new Car("MNO-2222", "Hyundai Tucson SUV"),
            new Truck("PQR-3333", "MAN TGX", 10.0)
        );

        // CONSUMER (Fundamentals) – prints registration result
        Consumer<Vehicle> registerAndPrint = v -> {
            boolean ok = service.registerVehicle(v);
            System.out.println("  [DEMO] " + (ok ? "Registered" : "Skipped") + ": " + v);
        };

        System.out.println("\n  [Demo data initialisation]");
        demoVehicles.get().forEach(registerAndPrint);

        // Park some vehicles automatically for demo richness
        service.parkVehicle("ABC-1234");
        service.parkVehicle("XYZ-5678");
        service.parkVehicle("MNO-2222");
    }

    // ─── Menu handlers ────────────────────────────────────────────────────────

    static void registerVehicle(ParkingService service, Scanner sc, ResourceBundle b) {
        System.out.print(b.getString("vehicle.type") + " (1-Car, 2-Motorcycle, 3-Truck): ");
        var type  = sc.nextLine();
        System.out.print(b.getString("vehicle.plate") + ": ");
        var plate = sc.nextLine();
        System.out.print(b.getString("vehicle.model") + ": ");
        var model = sc.nextLine();

        // SWITCH EXPRESSION (Fundamentals) returning Optional<Vehicle>
        Optional<Vehicle> vehicleOpt = switch (type) {
            case "1" -> Optional.of(new Car(plate, model));
            case "2" -> Optional.of(new Motorcycle(plate, model));
            case "3" -> {
                System.out.print("Cargo capacity (tons): ");
                try {
                    yield Optional.of(new Truck(plate, model,
                            Double.parseDouble(sc.nextLine())));
                } catch (NumberFormatException e) {
                    System.out.println("Invalid capacity.");
                    yield Optional.empty();
                }
            }
            default  -> {
                System.out.println(b.getString("error.type"));
                yield Optional.empty();
            }
        };

        vehicleOpt.ifPresentOrElse(
            v -> System.out.println(service.registerVehicle(v)
                    ? b.getString("success.register")
                    : "Vehicle already registered."),
            () -> System.out.println("No vehicle created.")
        );
    }

    static void parkVehicle(ParkingService service, Scanner sc, ResourceBundle b) {
        System.out.print(b.getString("vehicle.plate") + ": ");
        var ticket = service.parkVehicle(sc.nextLine());
        if (ticket != null) {
            System.out.println(b.getString("success.park"));
            System.out.println("  Ticket : " + ticket.ticketId());
            System.out.println("  Spot   : " + ticket.spotNumber());
            System.out.println("  Entry  : " + DateUtil.formatDateTime(ticket.entryTime()));
        } else {
            System.out.println(b.getString("error.notFound"));
        }
    }

    static void removeVehicle(ParkingService service, Scanner sc, ResourceBundle b) {
        System.out.print(b.getString("ticket.id") + ": ");
        var fee = service.removeVehicle(sc.nextLine());
        if (fee != null) {
            System.out.printf("%s $%.2f%n", b.getString("success.remove"), fee);
        } else {
            System.out.println(b.getString("error.ticket"));
        }
    }

    static void showStatistics(ParkingService service, ResourceBundle b) {
        var stats = service.getStatistics();
        System.out.println("\n=== " + b.getString("stats.title") + " ===");
        System.out.println("  " + b.getString("stats.total")     + ": " + stats.get("totalVehicles"));
        System.out.println("  " + b.getString("stats.parked")    + ": " + stats.get("parkedVehicles"));
        System.out.println("  " + b.getString("stats.available") + ": " + stats.get("availableSpots"));
        System.out.printf ("  %s: $%.2f%n", b.getString("stats.revenue"), stats.get("totalRevenue"));

        // min/max demo
        service.getFirstAlphabetically().ifPresent(v ->
            System.out.println("  First (alpha): " + v.getPlate()));
        service.getLastAlphabetically().ifPresent(v ->
            System.out.println("  Last  (alpha): " + v.getPlate()));

        // allMatch / anyMatch / noneMatch
        System.out.println("  All plates valid  : " + service.allVehiclesRegistered());
        System.out.println("  Any vehicle parked: " + service.anyVehicleParked());
        System.out.println("  None parked >24h  : " + service.noneParkedTooLong(24));

        // findFirst parked
        service.findFirstParked().ifPresent(v ->
            System.out.println("  First parked: " + Vehicle.describeVehicle(v)));
    }

    static void showFilteredVehicles(ParkingService service, Scanner sc, ResourceBundle b) {
        System.out.println(b.getString("filter.prompt"));
        System.out.print("> ");
        var search  = sc.nextLine();
        // PREDICATE lambda (Fundamentals)
        var results = service.filterVehicles(v ->
                v.getPlate().contains(search.toUpperCase()) ||
                v.getModel().toLowerCase().contains(search.toLowerCase()));

        if (results.isEmpty()) {
            System.out.println("  No vehicles found.");
        } else {
            // CONSUMER lambda via forEach
            results.forEach(v -> System.out.println("  " + Vehicle.describeVehicle(v)));
        }
    }

    static void showSortedVehicles(ParkingService service, Scanner sc, ResourceBundle b) {
        System.out.println(b.getString("sort.prompt"));
        System.out.print("> ");
        var criteria = sc.nextLine().trim().toLowerCase();

        // COMPARATOR.comparing (Fundamentals) + switch expression
        Comparator<Vehicle> comparator = switch (criteria) {
            case "plate" -> Comparator.comparing(Vehicle::getPlate);
            case "model" -> Comparator.comparing(Vehicle::getModel);
            default      -> Comparator.comparing(Vehicle::getType);
        };

        System.out.println("  Sorted by: " + criteria);
        service.getSortedVehicles(comparator)
               .forEach(v -> System.out.println("  " + Vehicle.describeVehicle(v)));

        // Distinct models demo
        System.out.println("\n  Distinct models (limit 5):");
        service.getDistinctModels(5)
               .forEach(m -> System.out.println("  - " + m));
    }

    static void processConcurrentParking(ParkingProcessor processor, Scanner sc, ResourceBundle b) {
        System.out.print(b.getString("concurrent.count") + ": ");
        int count;
        try { count = Integer.parseInt(sc.nextLine()); }
        catch (NumberFormatException e) { System.out.println("Invalid number."); return; }

        var plates = new java.util.ArrayList<String>();
        for (int i = 0; i < count; i++) {
            plates.add("CONC-" + String.format("%03d", i));
        }
        processor.processParkingRequests(plates);
    }

    static void showPartitionedData(ParkingService service, ResourceBundle b) {
        var partitioned = service.partitionVehiclesByParkingStatus();
        System.out.println("\n=== " + b.getString("partition.title") + " ===");
        System.out.println("  " + b.getString("partition.parked") + ":");
        partitioned.get(true).forEach(v ->
                System.out.println("    - " + Vehicle.describeVehicle(v)));
        System.out.println("  " + b.getString("partition.notParked") + ":");
        partitioned.get(false).forEach(v ->
                System.out.println("    - " + Vehicle.describeVehicle(v)));
    }

    static void showGroupedData(ParkingService service, ResourceBundle b) {
        var grouped = service.groupVehiclesByType();
        System.out.println("\n=== " + b.getString("group.title") + " ===");
        grouped.forEach((type, vehicles) -> {
            System.out.println("  " + type + " (" + vehicles.size() + "):");
            vehicles.forEach(v ->
                System.out.println("    - " + v.getPlate() + " " + v.getModel()
                        + " | " + v.dailyRateLabel()));
        });

        // Collectors.toMap demo
        System.out.println("\n  Plate → Vehicle map (Collectors.toMap):");
        service.getVehicleMap().entrySet().stream()
               .limit(3)
               .forEach(e -> System.out.println("    " + e.getKey()
                       + " → " + e.getValue().getModel()));
    }

    static void generateReport(ReportService reportService, ResourceBundle b) {
        reportService.generateFullReport();
        reportService.listReports();
        System.out.println(b.getString("report.generated"));
    }

    // ─── Advanced Streams demo (option 11) ───────────────────────────────────

    static void showAdvancedStreamsDemo(ParkingService service, ResourceBundle b) {
        System.out.println("\n=== " + b.getString("streams.title") + " ===");

        // count()
        System.out.println("  count (parked): " + service.countParked());

        // min() / max()
        System.out.println("  min (plate)   : "
                + service.getFirstAlphabetically().map(Vehicle::getPlate).orElse("none"));
        System.out.println("  max (plate)   : "
                + service.getLastAlphabetically().map(Vehicle::getPlate).orElse("none"));

        // findFirst + allMatch + anyMatch + noneMatch
        System.out.println("  findFirst(parked): "
                + service.findFirstParked().map(Vehicle::toString).orElse("none"));
        System.out.println("  allMatch(plates valid) : " + service.allVehiclesRegistered());
        System.out.println("  anyMatch(any parked)   : " + service.anyVehicleParked());
        System.out.println("  noneMatch(>24h parked) : " + service.noneParkedTooLong(24));

        // map() + distinct() + limit()
        System.out.println("  distinct models (limit 4):");
        service.getDistinctModels(4)
               .forEach(m -> System.out.println("    - " + m));

        // FUNCTION demo – apply vehicleSummary
        System.out.println("  Vehicle summaries (Function<Vehicle,String>):");
        service.filterVehicles(v -> true)
               .stream()
               .limit(4)
               .map(service.vehicleSummary)
               .forEach(s -> System.out.println("    " + s));

        // Pattern matching on sealed interface (Vehicle.describeVehicle)
        System.out.println("  Pattern matching (Vehicle.describeVehicle):");
        service.filterVehicles(v -> true)
               .forEach(v -> System.out.println("    " + Vehicle.describeVehicle(v)));
    }

    // ─── Event history + Gatherer demo (option 12) ───────────────────────────

    static void showEventHistory(ReportService reportService, ParkingService service,
                                 ResourceBundle b) {
        System.out.println("\n=== " + b.getString("events.title") + " ===");
        // Pattern matching on sealed VehicleEvent printed in ReportService
        reportService.printEventBatches(3);   // STREAM GATHERER (Java 25 extra)
        reportService.printLastReport();       // NIO2 Files.readString
    }

    // ─── Scoped Value demo (option 13) ───────────────────────────────────────

    /**
     * SCOPED VALUES (Java 25 Extra)
     * Demonstrates ScopedValue.where().run() — immutable, per-thread context
     * propagation without method parameter threading.
     */
    static void showScopedValueDemo() {
        System.out.println("\n=== Scoped Value Demo (Java 25) ===");
        System.out.println("  Current operator (outer): "
                + (CURRENT_OPERATOR.isBound() ? CURRENT_OPERATOR.get() : "<unbound>"));

        // Override operator for a nested context
        // Java 25 API: ScopedValue.where(key, value).run(action)
        ScopedValue.where(CURRENT_OPERATOR, "ADMIN-SESSION").run(() -> {
            System.out.println("  Current operator (inner): " + CURRENT_OPERATOR.get());
            performSensitiveOperation();
        });

        System.out.println("  Current operator (after inner): "
                + (CURRENT_OPERATOR.isBound() ? CURRENT_OPERATOR.get() : "<restored/unbound>"));
        System.out.println("  Note: ScopedValue is immutable within each scope.");
        System.out.println("  It carries context (e.g. operator ID) without passing");
        System.out.println("  it as a method parameter – safer than ThreadLocal.");
    }

    private static void performSensitiveOperation() {
        // Reads the operator from the Scoped Value – no parameter needed
        var op = CURRENT_OPERATOR.isBound() ? CURRENT_OPERATOR.get() : "UNKNOWN";
        System.out.println("  [Audit] Operation performed by: " + op);
    }
}
