package Module6;

import java.util.Locale;
import java.util.Scanner;

/**
 * module6.java
 * Strategy Pattern: Travel booking cost calculation (plane/train/bus)
 * - 3 strategies
 * - Can switch strategy at runtime
 * - Factors: distance, service class, passengers, discounts, baggage
 * - Input validation + basic error handling
 */
public class module6 {

    // ====== Strategy ======
    interface ICostCalculationStrategy {
        double calculateCost(TripRequest request);
        String name();
    }

    // ====== Data model ======
    static final class TripRequest {
        private final double distanceKm;
        private final ServiceClass serviceClass;
        private final int passengers;
        private final boolean childDiscount;
        private final boolean seniorDiscount;
        private final int baggageCount;

        TripRequest(double distanceKm,
                    ServiceClass serviceClass,
                    int passengers,
                    boolean childDiscount,
                    boolean seniorDiscount,
                    int baggageCount) {

            if (distanceKm <= 0) throw new IllegalArgumentException("Distance must be > 0");
            if (passengers <= 0) throw new IllegalArgumentException("Passengers must be > 0");
            if (baggageCount < 0) throw new IllegalArgumentException("Baggage count must be >= 0");
            if (serviceClass == null) throw new IllegalArgumentException("Service class is required");

            this.distanceKm = distanceKm;
            this.serviceClass = serviceClass;
            this.passengers = passengers;
            this.childDiscount = childDiscount;
            this.seniorDiscount = seniorDiscount;
            this.baggageCount = baggageCount;
        }

        public double getDistanceKm() { return distanceKm; }
        public ServiceClass getServiceClass() { return serviceClass; }
        public int getPassengers() { return passengers; }
        public boolean hasChildDiscount() { return childDiscount; }
        public boolean hasSeniorDiscount() { return seniorDiscount; }
        public int getBaggageCount() { return baggageCount; }
    }

    enum ServiceClass { ECONOMY, BUSINESS }

    enum TransportType { PLANE, TRAIN, BUS }

    // ====== Strategies ======
    static final class PlaneStrategy implements ICostCalculationStrategy {
        @Override public String name() { return "Plane"; }

        @Override
        public double calculateCost(TripRequest r) {
            // base: 0.50 per km per passenger (then factors)
            double costPerPassenger = r.getDistanceKm() * 0.50;

            // business multiplier
            if (r.getServiceClass() == ServiceClass.BUSINESS) costPerPassenger *= 1.50;

            // baggage (per passenger trip): each bag +30
            costPerPassenger += r.getBaggageCount() * 30.0;

            // discounts (applied after base)
            if (r.hasChildDiscount()) costPerPassenger *= 0.90;   // -10%
            if (r.hasSeniorDiscount()) costPerPassenger *= 0.85;  // -15%

            // total
            return costPerPassenger * r.getPassengers();
        }
    }

    static final class TrainStrategy implements ICostCalculationStrategy {
        @Override public String name() { return "Train"; }

        @Override
        public double calculateCost(TripRequest r) {
            double costPerPassenger = r.getDistanceKm() * 0.20;

            if (r.getServiceClass() == ServiceClass.BUSINESS) costPerPassenger *= 1.30;

            // baggage cheaper on train
            costPerPassenger += r.getBaggageCount() * 10.0;

            if (r.hasChildDiscount()) costPerPassenger *= 0.95;   // -5%
            if (r.hasSeniorDiscount()) costPerPassenger *= 0.90;  // -10%

            return costPerPassenger * r.getPassengers();
        }
    }

    static final class BusStrategy implements ICostCalculationStrategy {
        @Override public String name() { return "Bus"; }

        @Override
        public double calculateCost(TripRequest r) {
            double costPerPassenger = r.getDistanceKm() * 0.10;

            // bus usually no business class; we can still apply small comfort multiplier
            if (r.getServiceClass() == ServiceClass.BUSINESS) costPerPassenger *= 1.10;

            // baggage minimal fee
            costPerPassenger += r.getBaggageCount() * 5.0;

            if (r.hasChildDiscount()) costPerPassenger *= 0.90;
            if (r.hasSeniorDiscount()) costPerPassenger *= 0.92;

            return costPerPassenger * r.getPassengers();
        }
    }

    // ====== Context ======
    static final class TravelBookingContext {
        private ICostCalculationStrategy strategy;

        public void setStrategy(ICostCalculationStrategy strategy) {
            if (strategy == null) throw new IllegalArgumentException("Strategy cannot be null");
            this.strategy = strategy;
        }

        public double calculate(TripRequest request) {
            if (strategy == null) throw new IllegalStateException("No strategy selected");
            return strategy.calculateCost(request);
        }

        public String currentStrategyName() {
            return (strategy == null) ? "None" : strategy.name();
        }
    }

    // ====== Simple strategy factory ======
    static ICostCalculationStrategy strategyFor(TransportType type) {
        return switch (type) {
            case PLANE -> new PlaneStrategy();
            case TRAIN -> new TrainStrategy();
            case BUS -> new BusStrategy();
        };
    }

    // ====== CLI (client code) ======
    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        Scanner sc = new Scanner(System.in);

        System.out.println("=== Travel Booking (Strategy Pattern) ===");
        System.out.println("Transport: plane / train / bus");
        System.out.print("Enter transport: ");
        TransportType transport = readTransport(sc);

        System.out.print("Enter distance (km): ");
        double distance = readPositiveDouble(sc);

        System.out.print("Enter passengers: ");
        int passengers = readPositiveInt(sc);

        System.out.print("Service class (economy/business): ");
        ServiceClass serviceClass = readServiceClass(sc);

        System.out.print("Child discount? (y/n): ");
        boolean childDiscount = readYesNo(sc);

        System.out.print("Senior discount? (y/n): ");
        boolean seniorDiscount = readYesNo(sc);

        System.out.print("Baggage count (0..): ");
        int baggage = readNonNegativeInt(sc);

        TripRequest request;
        try {
            request = new TripRequest(distance, serviceClass, passengers, childDiscount, seniorDiscount, baggage);
        } catch (IllegalArgumentException ex) {
            System.out.println("Input error: " + ex.getMessage());
            return;
        }

        TravelBookingContext context = new TravelBookingContext();
        context.setStrategy(strategyFor(transport));

        double total = context.calculate(request);
        System.out.printf("Strategy: %s%n", context.currentStrategyName());
        System.out.printf("Total cost: %.2f%n", total);

        // Show "change strategy on the fly"
        System.out.println();
        System.out.println("Change strategy on the fly? (y/n): ");
        if (readYesNo(sc)) {
            System.out.print("New transport (plane/train/bus): ");
            TransportType newTransport = readTransport(sc);
            context.setStrategy(strategyFor(newTransport));

            double newTotal = context.calculate(request);
            System.out.printf("New strategy: %s%n", context.currentStrategyName());
            System.out.printf("New total cost: %.2f%n", newTotal);
        }

        System.out.println("Done.");
    }

    // ====== Input helpers ======
    private static TransportType readTransport(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim().toLowerCase();
            switch (s) {
                case "plane" -> { return TransportType.PLANE; }
                case "train" -> { return TransportType.TRAIN; }
                case "bus" -> { return TransportType.BUS; }
                default -> {
                    System.out.print("Invalid. Enter plane/train/bus: ");
                }
            }
        }
    }

    private static ServiceClass readServiceClass(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim().toLowerCase();
            switch (s) {
                case "economy" -> { return ServiceClass.ECONOMY; }
                case "business" -> { return ServiceClass.BUSINESS; }
                default -> System.out.print("Invalid. Enter economy/business: ");
            }
        }
    }

    private static boolean readYesNo(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.print("Enter y/n: ");
        }
    }

    private static double readPositiveDouble(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim();
            try {
                double v = Double.parseDouble(s);
                if (v > 0) return v;
            } catch (NumberFormatException ignored) {}
            System.out.print("Invalid. Enter a number > 0: ");
        }
    }

    private static int readPositiveInt(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(s);
                if (v > 0) return v;
            } catch (NumberFormatException ignored) {}
            System.out.print("Invalid. Enter integer > 0: ");
        }
    }

    private static int readNonNegativeInt(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(s);
                if (v >= 0) return v;
            } catch (NumberFormatException ignored) {}
            System.out.print("Invalid. Enter integer >= 0: ");
        }
    }
}