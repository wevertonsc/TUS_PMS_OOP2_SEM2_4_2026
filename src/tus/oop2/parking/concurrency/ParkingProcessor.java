package tus.oop2.parking.concurrency;

import tus.oop2.parking.domain.*;
import tus.oop2.parking.service.ParkingService;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * CONCURRENCY (Advanced)
 * Uses ExecutorService + Callable to process multiple parking requests in parallel.
 *
 * Also demonstrates:
 * – invokeAll() with list of Callable<String>
 * – Future.get() result retrieval
 * – Graceful shutdown with awaitTermination
 */
public class ParkingProcessor {

    private final ParkingService service;
    private final ExecutorService executor;

    public ParkingProcessor(ParkingService service) {
        this.service  = service;
        this.executor = Executors.newFixedThreadPool(5);
    }

    /**
     * Processes a batch of vehicle plates concurrently using Callable list.
     * Each Callable attempts to park one vehicle and returns a result string.
     */
    public void processParkingRequests(List<String> plates) {
        // First register temp vehicles so they can be parked
        plates.forEach(plate -> {
            var car = new Car(plate, "TempCar-" + plate);
            service.registerVehicle(car);
        });

        // Build Callable list – each callable parks one vehicle
        List<Callable<String>> callables = plates.stream()
                .map(plate -> (Callable<String>) () -> {
                    var ticket = service.parkVehicle(plate);
                    return ticket != null
                            ? "  ✓ Parked: " + plate + " → ticket " + ticket.ticketId()
                              + " spot " + ticket.spotNumber()
                            : "  ✗ Failed: " + plate + " (no spot or not registered)";
                })
                .collect(Collectors.toList());

        System.out.println("\n  --- Concurrent Parking (" + plates.size() + " requests) ---");
        try {
            List<Future<String>> futures = executor.invokeAll(callables);
            for (Future<String> future : futures) {
                System.out.println(future.get());
            }
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("  Error during concurrent parking: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Processes a mixed list of park/remove operations concurrently.
     * Demonstrates Callable returning typed results.
     */
    public Map<String, Double> processBatchRemoval(List<String> ticketIds) {
        List<Callable<AbstractMap.SimpleEntry<String, Double>>> callables = ticketIds.stream()
                .map(id -> (Callable<AbstractMap.SimpleEntry<String, Double>>) () -> {
                    Double fee = service.removeVehicle(id);
                    return new AbstractMap.SimpleEntry<>(id, fee != null ? fee : -1.0);
                })
                .collect(Collectors.toList());

        Map<String, Double> results = new LinkedHashMap<>();
        try {
            List<Future<AbstractMap.SimpleEntry<String, Double>>> futures =
                    executor.invokeAll(callables);
            for (var f : futures) {
                var entry = f.get();
                results.put(entry.getKey(), entry.getValue());
            }
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("  Batch removal error: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
        return results;
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
