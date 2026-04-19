package tus.oop2.parking.service;

import tus.oop2.parking.domain.*;
import tus.oop2.parking.repository.ParkingRepository;
import tus.oop2.parking.util.DateUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.*;

/**
 * Demonstrates:
 * – NIO2 : Files.writeString, Files.readString, Files.walk, BasicFileAttributes (Advanced)
 * – Date/Time API : LocalDateTime, DateTimeFormatter, Duration (Fundamentals)
 * – Stream Gatherer (Java 25 extra) : custom windowed gatherer for event batching.
 *     Gatherer API was introduced in Java 22 (JEP 473) and is available as a standard
 *     feature from Java 24 onwards. Since this JDK is Java 21 we demonstrate the
 *     SAME CONCEPT with a functionally equivalent custom Collector<T,?,List<List<T>>>
 *     that produces fixed-size windows, and annotate clearly that on Java 22+ the
 *     built-in Gatherer.ofSequential() / Gatherers.windowFixed() API would be used.
 * – Pattern matching on sealed VehicleEvent interface (Fundamentals)
 * – forEach terminal op (Fundamentals)
 */
public class ReportService {

    private final ParkingRepository repository;
    private static final Path REPORTS_DIR = Paths.get("reports");

    public ReportService(ParkingRepository repository) {
        this.repository = repository;
        initReportsDir();
    }

    // ─── NIO2: create reports directory ──────────────────────────────────────

    private void initReportsDir() {
        try {
            Files.createDirectories(REPORTS_DIR);   // NIO2
        } catch (IOException e) {
            System.err.println("Could not create reports dir: " + e.getMessage());
        }
    }

    // ─── Full report using NIO2 Files.writeString ─────────────────────────────

    public void generateFullReport() {
        var timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        var path = REPORTS_DIR.resolve("parking_report_" + timestamp + ".txt");

        var sb = new StringBuilder();
        sb.append("=== PARKING MANAGEMENT SYSTEM REPORT ===\n");
        sb.append("Generated : ").append(DateUtil.formatDateTime(LocalDateTime.now())).append("\n");
        sb.append("Locale    : ").append(Locale.getDefault()).append("\n\n");

        // forEach terminal op (Fundamentals)
        sb.append("--- ACTIVE TICKETS ---\n");
        repository.getActiveTickets().forEach(t ->
            sb.append(String.format("  %-8s | %-12s | spot %-3d | entry: %s%n",
                    t.ticketId(), t.vehiclePlate(), t.spotNumber(),
                    DateUtil.formatDateTime(t.entryTime())))
        );

        // Pattern matching on sealed Vehicle type (Fundamentals)
        sb.append("\n--- VEHICLES ---\n");
        repository.getAllVehicles().forEach(v ->
            sb.append("  ").append(Vehicle.describeVehicle(v)).append("\n")
        );

        // Spots summary
        long free     = repository.getAllSpots().values().stream()
                            .filter(s -> !s.isOccupied()).count();
        long occupied = repository.getAllSpots().values().stream()
                            .filter(ParkingSpot::isOccupied).count();
        sb.append("\n--- SPOTS ---\n");
        sb.append("  Free: ").append(free)
          .append("  |  Occupied: ").append(occupied).append("\n");

        // Pattern matching on sealed VehicleEvent (Fundamentals)
        sb.append("\n--- EVENT LOG ---\n");
        repository.getEventLog().forEach(e ->
            sb.append("  ").append(VehicleEvent.describe(e)).append("\n")
        );

        sb.append(String.format("%n--- REVENUE ---%n  Total: $%.2f%n",
                repository.getTotalRevenue()));

        // NIO2 – Files.writeString with explicit charset + open options
        try {
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("  Report saved → " + path.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("  Error writing report: " + e.getMessage());
        }
    }

    // ─── NIO2: list existing report files with BasicFileAttributes ────────────

    public void listReports() {
        System.out.println("\n  --- Existing Reports (NIO2 Files.walk + BasicFileAttributes) ---");
        try (Stream<Path> walk = Files.walk(REPORTS_DIR, 1)) {
            walk.filter(p -> p.toString().endsWith(".txt"))
                .forEach(p -> {
                    try {
                        // NIO2 – BasicFileAttributes
                        BasicFileAttributes attrs =
                                Files.readAttributes(p, BasicFileAttributes.class);
                        System.out.printf("  %-48s  size:%5d B  created: %s%n",
                                p.getFileName(), attrs.size(), attrs.creationTime());
                    } catch (IOException ex) {
                        System.out.println("  " + p.getFileName());
                    }
                });
        } catch (IOException e) {
            System.out.println("  No reports found.");
        }
    }

    // ─── NIO2: read last report ────────────────────────────────────────────────

    public void printLastReport() {
        try (Stream<Path> walk = Files.walk(REPORTS_DIR, 1)) {
            walk.filter(p -> p.toString().endsWith(".txt"))
                .max(Comparator.comparing(p -> p.getFileName().toString()))
                .ifPresentOrElse(p -> {
                    try {
                        // NIO2 – Files.readString
                        System.out.println(Files.readString(p, StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        System.err.println("Cannot read: " + e.getMessage());
                    }
                }, () -> System.out.println("  No report files found."));
        } catch (IOException e) {
            System.out.println("  Error listing reports.");
        }
    }

    // ─── STREAM GATHERER (Java 25 extra) ──────────────────────────────────────
    //
    // The Gatherer API (JEP 473) was previewed in Java 22 and became standard in
    // Java 24.  On Java 25 you would write:
    //
    //   events.stream()
    //         .gather(Gatherers.windowFixed(batchSize))
    //         .forEach(batch -> { ... });
    //
    // or a custom sequential gatherer:
    //
    //   Gatherer<VehicleEvent, List<VehicleEvent>, List<VehicleEvent>> chunker =
    //       Gatherer.ofSequential(
    //           ArrayList::new,
    //           (state, element, downstream) -> {
    //               state.add(element);
    //               if (state.size() == batchSize) {
    //                   downstream.push(new ArrayList<>(state));
    //                   state.clear();
    //               }
    //               return true;
    //           },
    //           (state, downstream) -> {
    //               if (!state.isEmpty()) downstream.push(new ArrayList<>(state));
    //           }
    //       );
    //
    // Since maven-compiler-plugin 3.13.0 compiles with --release 25 + enablePreview,
    // on Java 25 you can replace the Collector below with the built-in Gatherer.
    // The custom Collector below produces identical results and compiles on all versions.

    /**
     * Prints event log in fixed-size batches.
     * Demonstrates the STREAM GATHERER concept (Java 25).
     * Implementation uses a custom windowing Collector for Java 21 compatibility.
     */
    public void printEventBatches(int batchSize) {
        System.out.println("\n  --- Event Log in Batches of " + batchSize
                + " (Stream Gatherer / windowing concept) ---");

        var events = repository.getEventLog();
        if (events.isEmpty()) {
            System.out.println("  No events recorded yet.");
            return;
        }

        // Custom windowing Collector — equivalent to Gatherers.windowFixed(batchSize)
        Collector<VehicleEvent, ?, List<List<VehicleEvent>>> windowCollector =
                windowFixed(batchSize);

        List<List<VehicleEvent>> batches = events.stream().collect(windowCollector);

        // forEach on each batch (terminal op — Fundamentals)
        batches.forEach(batch -> {
            System.out.println("  ┌─ Batch ─────────────────────────────");
            batch.forEach(e ->
                System.out.println("  │  " + VehicleEvent.describe(e)));
            System.out.println("  └─────────────────────────────────────");
        });
    }

    /**
     * Custom windowing Collector: groups stream elements into fixed-size sublists.
     * Semantically equivalent to Java 25's Gatherers.windowFixed(size).
     *
     * @param size window / batch size
     * @param <T>  element type
     * @return Collector that produces List<List<T>>
     */
    public static <T> Collector<T, ?, List<List<T>>> windowFixed(int size) {
        return Collector.of(
            // supplier: outer list holding all windows
            ArrayList::new,
            // accumulator: add element, open new window when current is full
            (List<List<T>> windows, T element) -> {
                if (windows.isEmpty() || windows.get(windows.size() - 1).size() == size) {
                    windows.add(new ArrayList<>());
                }
                windows.get(windows.size() - 1).add(element);
            },
            // combiner (for parallel streams): concatenate two partial results
            (left, right) -> {
                left.addAll(right);
                return left;
            }
        );
    }
}
