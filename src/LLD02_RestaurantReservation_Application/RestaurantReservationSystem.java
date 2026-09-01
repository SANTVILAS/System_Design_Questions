package LLD02_RestaurantReservation_Application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/*
 * ============================================================
 * 1. ENUMS
 * ============================================================
 */

/*
 * Represents the current state of a restaurant table.
 *
 * AVAILABLE -> Table can be reserved
 * BLOCKED    -> Restaurant has temporarily blocked the table
 */
enum TableStatus {
    AVAILABLE,
    BLOCKED
}


/*
 * Represents the lifecycle of a reservation.
 */
enum ReservationStatus {
    CONFIRMED,
    CANCELLED
}


/*
 * ============================================================
 * 2. CUSTOMER
 * ============================================================
 */

/*
 * Represents a customer who wants to reserve a table.
 */
class Customer {

    private final int id;
    private final String name;
    private final String phone;

    public Customer(int id, String name, String phone) {
        this.id = id;
        this.name = name;
        this.phone = phone;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }
}


/*
 * ============================================================
 * 3. RESTAURANT TABLE
 * ============================================================
 */

/*
 * Represents one physical table inside a restaurant.
 *
 * Example:
 *
 * Table 101 -> capacity 2
 * Table 102 -> capacity 4
 * Table 103 -> capacity 6
 */
class RestaurantTable {

    private final int id;
    private final int restaurantId;
    private final int capacity;

    private TableStatus status;

    public RestaurantTable(
            int id,
            int restaurantId,
            int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Table capacity must be greater than 0");
        }

        this.id = id;
        this.restaurantId = restaurantId;
        this.capacity = capacity;
        this.status = TableStatus.AVAILABLE;
    }

    public int getId() {
        return id;
    }

    public int getRestaurantId() {
        return restaurantId;
    }

    public int getCapacity() {
        return capacity;
    }

    public TableStatus getStatus() {
        return status;
    }

    /*
     * Restaurant can block a table.
     *
     * Example:
     * Table is under maintenance.
     */
    public void block() {
        status = TableStatus.BLOCKED;
    }

    /*
     * Restaurant can make the table available again.
     */
    public void unblock() {
        status = TableStatus.AVAILABLE;
    }
}


/*
 * ============================================================
 * 4. RESTAURANT
 * ============================================================
 */

/*
 * Represents a restaurant.
 *
 * One restaurant can contain many tables.
 */
class Restaurant {

    private final int id;
    private final String name;
    private final String location;

    private final List<RestaurantTable> tables;

    public Restaurant(
            int id,
            String name,
            String location) {

        this.id = id;
        this.name = name;
        this.location = location;
        this.tables = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLocation() {
        return location;
    }

    /*
     * Add a table to this restaurant.
     */
    public void addTable(RestaurantTable table) {

        if (table == null) {
            throw new IllegalArgumentException(
                    "Table cannot be null");
        }

        /*
         * Make sure the table actually belongs
         * to this restaurant.
         */
        if (table.getRestaurantId() != id) {
            throw new IllegalArgumentException(
                    "Table belongs to another restaurant");
        }

        tables.add(table);
    }

    public List<RestaurantTable> getTables() {
        return tables;
    }
}


/*
 * ============================================================
 * 5. RESERVATION
 * ============================================================
 */

/*
 * Represents a booking made by a customer.
 *
 * A reservation answers:
 *
 * WHO?
 * -> customerId
 *
 * WHERE?
 * -> restaurantId + tableId
 *
 * WHEN?
 * -> startTime + endTime
 */
class Reservation {

    private final int id;

    private final int customerId;
    private final int restaurantId;
    private final int tableId;

    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    private ReservationStatus status;

    public Reservation(
            int id,
            int customerId,
            int restaurantId,
            int tableId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        /*
         * Basic validation.
         */
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Start time and end time are required");
        }

        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }

        this.id = id;
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.tableId = tableId;
        this.startTime = startTime;
        this.endTime = endTime;

        /*
         * Newly created reservation is confirmed.
         */
        this.status = ReservationStatus.CONFIRMED;
    }

    public int getId() {
        return id;
    }

    public int getCustomerId() {
        return customerId;
    }

    public int getRestaurantId() {
        return restaurantId;
    }

    public int getTableId() {
        return tableId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    /*
     * Cancel this reservation.
     */
    public void cancel() {
        status = ReservationStatus.CANCELLED;
    }

    /*
     * --------------------------------------------------------
     * IMPORTANT BUSINESS LOGIC
     * --------------------------------------------------------
     *
     * Check whether this reservation overlaps
     * with a new requested time.
     *
     * Existing reservation:
     *
     * 8:00 ---------------- 9:30
     *
     * New request:
     *
     *       8:30 ---------------- 10:00
     *
     * They overlap -> TRUE
     *
     * If:
     *
     * Existing:
     * 8:00 -------- 9:30
     *
     * New:
     *                 9:30 -------- 11:00
     *
     * No overlap -> FALSE
     */
    public boolean overlaps(
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd) {

        return startTime.isBefore(requestedEnd)
                && requestedStart.isBefore(endTime);
    }
}


/*
 * ============================================================
 * 6. RESERVATION REPOSITORY
 * ============================================================
 */

/*
 * Repository is responsible for storing and retrieving
 * reservations.
 *
 * In a real application:
 *
 * ReservationRepository
 *          |
 *          v
 *      Database
 *
 * Here we use HashMap/ConcurrentHashMap to simulate
 * the database.
 */
class ReservationRepository {

    private final Map<Integer, Reservation> reservations
            = new ConcurrentHashMap<>();


    /*
     * Save a reservation.
     */
    public void save(Reservation reservation) {

        reservations.put(
                reservation.getId(),
                reservation);
    }


    /*
     * Find reservation by ID.
     */
    public Reservation findById(int reservationId) {

        return reservations.get(reservationId);
    }


    /*
     * Find all active reservations
     * for a particular table.
     */
    public List<Reservation> findByTableId(int tableId) {

        List<Reservation> result = new ArrayList<>();

        for (Reservation reservation :
                reservations.values()) {

            /*
             * Cancelled reservations should not
             * block the table.
             */
            if (reservation.getTableId() == tableId
                    && reservation.getStatus()
                    == ReservationStatus.CONFIRMED) {

                result.add(reservation);
            }
        }

        return result;
    }
}


/*
 * ============================================================
 * 7. RESTAURANT REPOSITORY
 * ============================================================
 */

/*
 * Repository responsible for restaurant data.
 */
class RestaurantRepository {

    private final Map<Integer, Restaurant> restaurants
            = new ConcurrentHashMap<>();


    /*
     * Save restaurant.
     */
    public void save(Restaurant restaurant) {

        restaurants.put(
                restaurant.getId(),
                restaurant);
    }


    /*
     * Find restaurant by ID.
     */
    public Restaurant findById(int restaurantId) {

        return restaurants.get(restaurantId);
    }
}


/*
 * ============================================================
 * 8. RESERVATION SERVICE
 * ============================================================
 */

/*
 * ReservationService contains the BUSINESS LOGIC.
 *
 * This is the most important class for the interview.
 *
 * Main responsibilities:
 *
 * 1. Check table availability
 * 2. Select suitable table
 * 3. Create reservation
 * 4. Cancel reservation
 * 5. Prevent double booking
 */
class ReservationService {

    private final RestaurantRepository restaurantRepository;

    private final ReservationRepository reservationRepository;

    /*
     * In a real production system, the database would
     * normally generate the reservation ID.
     *
     * This is only for our in-memory example.
     */
    private int nextReservationId = 1;


    public ReservationService(
            RestaurantRepository restaurantRepository,
            ReservationRepository reservationRepository) {

        this.restaurantRepository = restaurantRepository;
        this.reservationRepository = reservationRepository;
    }


    /*
     * ========================================================
     * 8.1 FIND AVAILABLE TABLES
     * ========================================================
     *
     * Customer provides:
     *
     * Restaurant
     * Number of guests
     * Start time
     * End time
     *
     * We return all suitable tables.
     */
    public List<RestaurantTable> findAvailableTables(
            int restaurantId,
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        validateReservationRequest(
                numberOfGuests,
                startTime,
                endTime);


        /*
         * Find restaurant.
         */
        Restaurant restaurant =
                restaurantRepository.findById(restaurantId);

        if (restaurant == null) {
            throw new IllegalArgumentException(
                    "Restaurant not found");
        }


        List<RestaurantTable> availableTables =
                new ArrayList<>();


        /*
         * Check every table in the restaurant.
         */
        for (RestaurantTable table :
                restaurant.getTables()) {


            /*
             * RULE 1:
             *
             * Table capacity must be enough
             * for the number of guests.
             *
             * Example:
             *
             * Guests = 4
             *
             * Table capacity = 2
             * -> Cannot use
             */
            if (table.getCapacity() < numberOfGuests) {
                continue;
            }


            /*
             * RULE 2:
             *
             * Table must not be blocked.
             */
            if (table.getStatus()
                    != TableStatus.AVAILABLE) {

                continue;
            }


            /*
             * RULE 3:
             *
             * Table must not already have
             * a reservation during this time.
             */
            if (!isTableAvailable(
                    table.getId(),
                    startTime,
                    endTime)) {

                continue;
            }


            /*
             * All conditions passed.
             */
            availableTables.add(table);
        }


        /*
         * Sort tables by capacity.
         *
         * Example:
         *
         * Customer needs 4 people.
         *
         * Table 102 -> 4 seats
         * Table 103 -> 6 seats
         *
         * We prefer Table 102.
         *
         * This prevents wasting large tables.
         */
        availableTables.sort(
                Comparator.comparingInt(
                        RestaurantTable::getCapacity));


        return availableTables;
    }


    /*
     * ========================================================
     * 8.2 CHECK WHETHER A TABLE IS AVAILABLE
     * ========================================================
     */
    private boolean isTableAvailable(
            int tableId,
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd) {


        /*
         * Get all active reservations
         * for this table.
         */
        List<Reservation> reservations =
                reservationRepository
                        .findByTableId(tableId);


        /*
         * Compare requested time with every
         * existing reservation.
         */
        for (Reservation reservation :
                reservations) {

            if (reservation.overlaps(
                    requestedStart,
                    requestedEnd)) {

                /*
                 * Even one overlapping reservation
                 * means the table is unavailable.
                 */
                return false;
            }
        }


        /*
         * No overlapping reservation found.
         */
        return true;
    }


    /*
     * ========================================================
     * 8.3 CREATE RESERVATION
     * ========================================================
     *
     * IMPORTANT:
     *
     * Availability check + reservation creation
     * must be treated as one critical operation.
     *
     * Otherwise two customers could book the same table
     * at the same time.
     */
    public synchronized Reservation createReservation(
            int customerId,
            int restaurantId,
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {


        validateReservationRequest(
                numberOfGuests,
                startTime,
                endTime);


        /*
         * STEP 1:
         *
         * Find available tables.
         */
        List<RestaurantTable> availableTables =
                findAvailableTables(
                        restaurantId,
                        numberOfGuests,
                        startTime,
                        endTime);


        /*
         * No table available.
         */
        if (availableTables.isEmpty()) {

            throw new IllegalStateException(
                    "No table available for requested time");
        }


        /*
         * STEP 2:
         *
         * Select the first table.
         *
         * findAvailableTables() already sorted
         * tables by capacity.
         *
         * Therefore this is the smallest suitable table.
         */
        RestaurantTable selectedTable =
                availableTables.get(0);


        /*
         * STEP 3:
         *
         * Generate reservation ID.
         */
        int reservationId = nextReservationId++;


        /*
         * STEP 4:
         *
         * Create reservation object.
         */
        Reservation reservation =
                new Reservation(
                        reservationId,
                        customerId,
                        restaurantId,
                        selectedTable.getId(),
                        startTime,
                        endTime);


        /*
         * STEP 5:
         *
         * Store reservation.
         */
        reservationRepository.save(reservation);


        /*
         * STEP 6:
         *
         * Return created reservation.
         */
        return reservation;
    }


    /*
     * ========================================================
     * 8.4 CANCEL RESERVATION
     * ========================================================
     */
    public void cancelReservation(
            int reservationId) {


        /*
         * Find reservation.
         */
        Reservation reservation =
                reservationRepository
                        .findById(reservationId);


        /*
         * Reservation doesn't exist.
         */
        if (reservation == null) {

            throw new IllegalArgumentException(
                    "Reservation not found");
        }


        /*
         * Already cancelled.
         */
        if (reservation.getStatus()
                == ReservationStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Reservation already cancelled");
        }


        /*
         * Mark reservation as cancelled.
         *
         * We don't delete it.
         *
         * This is useful because we may want
         * to maintain booking history.
         */
        reservation.cancel();
    }


    /*
     * ========================================================
     * 8.5 GET RESERVATION
     * ========================================================
     */
    public Reservation getReservation(
            int reservationId) {

        Reservation reservation =
                reservationRepository
                        .findById(reservationId);

        if (reservation == null) {

            throw new IllegalArgumentException(
                    "Reservation not found");
        }

        return reservation;
    }


    /*
     * ========================================================
     * 8.6 VALIDATE REQUEST
     * ========================================================
     */
    private void validateReservationRequest(
            int numberOfGuests,
            LocalDateTime startTime,
            LocalDateTime endTime) {


        if (numberOfGuests <= 0) {

            throw new IllegalArgumentException(
                    "Number of guests must be greater than 0");
        }


        if (startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                    "Start time and end time are required");
        }


        if (!startTime.isBefore(endTime)) {

            throw new IllegalArgumentException(
                    "Start time must be before end time");
        }
    }
}


/*
 * ============================================================
 * 9. MAIN CLASS
 * ============================================================
 *
 * This class is only for demonstrating how the system works.
 *
 * In a real Spring Boot application this responsibility
 * would be handled by Controller / API layer.
 */
public class RestaurantReservationSystem {

    public static void main(String[] args) {


        /*
         * ====================================================
         * STEP 1: CREATE REPOSITORIES
         * ====================================================
         */

        RestaurantRepository restaurantRepository =
                new RestaurantRepository();

        ReservationRepository reservationRepository =
                new ReservationRepository();


        /*
         * ====================================================
         * STEP 2: CREATE RESTAURANT
         * ====================================================
         */

        Restaurant restaurant =
                new Restaurant(
                        1,
                        "Tasty Restaurant",
                        "Pune");


        /*
         * ====================================================
         * STEP 3: ADD TABLES
         * ====================================================
         *
         * Restaurant has:
         *
         * Table 101 -> 2 seats
         * Table 102 -> 4 seats
         * Table 103 -> 6 seats
         */

        restaurant.addTable(
                new RestaurantTable(
                        101,
                        1,
                        2));

        restaurant.addTable(
                new RestaurantTable(
                        102,
                        1,
                        4));

        restaurant.addTable(
                new RestaurantTable(
                        103,
                        1,
                        6));


        /*
         * ====================================================
         * STEP 4: SAVE RESTAURANT
         * ====================================================
         */

        restaurantRepository.save(restaurant);


        /*
         * ====================================================
         * STEP 5: CREATE RESERVATION SERVICE
         * ====================================================
         */

        ReservationService reservationService =
                new ReservationService(
                        restaurantRepository,
                        reservationRepository);


        /*
         * ====================================================
         * STEP 6: CREATE CUSTOMERS
         * ====================================================
         */

        Customer customer1 =
                new Customer(
                        501,
                        "Santvilas",
                        "9999999999");

        Customer customer2 =
                new Customer(
                        502,
                        "Rahul",
                        "8888888888");

        Customer customer3 =
                new Customer(
                        503,
                        "Amit",
                        "7777777777");


        /*
         * ====================================================
         * STEP 7: DEFINE REQUESTED TIME
         * ====================================================
         *
         * Customer wants:
         *
         * 4 people
         * 8:00 PM -> 9:30 PM
         */

        LocalDateTime startTime =
                LocalDateTime.of(
                        2026,
                        8,
                        27,
                        20,
                        0);

        LocalDateTime endTime =
                LocalDateTime.of(
                        2026,
                        8,
                        27,
                        21,
                        30);


        /*
         * ====================================================
         * STEP 8: CHECK AVAILABLE TABLES
         * ====================================================
         */

        List<RestaurantTable> availableTables =
                reservationService.findAvailableTables(
                        restaurant.getId(),
                        4,
                        startTime,
                        endTime);


        System.out.println(
                "========== AVAILABLE TABLES ==========");

        for (RestaurantTable table :
                availableTables) {

            System.out.println(
                    "Table ID: "
                            + table.getId()
                            + " | Capacity: "
                            + table.getCapacity());
        }


        /*
         * ====================================================
         * STEP 9: CREATE FIRST RESERVATION
         * ====================================================
         */

        Reservation reservation1 =
                reservationService.createReservation(
                        customer1.getId(),
                        restaurant.getId(),
                        4,
                        startTime,
                        endTime);


        System.out.println(
                "\n========== RESERVATION 1 ==========");

        printReservation(
                reservation1,
                customer1);


        /*
         * ====================================================
         * STEP 10: CREATE SECOND RESERVATION
         * ====================================================
         *
         * Same restaurant
         * Same time
         * Same number of guests
         *
         * Table 102 is already occupied.
         *
         * Therefore system should choose Table 103.
         */

        Reservation reservation2 =
                reservationService.createReservation(
                        customer2.getId(),
                        restaurant.getId(),
                        4,
                        startTime,
                        endTime);


        System.out.println(
                "\n========== RESERVATION 2 ==========");

        printReservation(
                reservation2,
                customer2);


        /*
         * ====================================================
         * STEP 11: TRY THIRD RESERVATION
         * ====================================================
         *
         * Both suitable tables are now occupied:
         *
         * Table 102 -> Customer 1
         * Table 103 -> Customer 2
         *
         * So customer 3 should fail.
         */

        try {

            reservationService.createReservation(
                    customer3.getId(),
                    restaurant.getId(),
                    4,
                    startTime,
                    endTime);

        } catch (Exception e) {

            System.out.println(
                    "\nThird booking failed: "
                            + e.getMessage());
        }


        /*
         * ====================================================
         * STEP 12: CANCEL FIRST RESERVATION
         * ====================================================
         */

        reservationService.cancelReservation(
                reservation1.getId());


        System.out.println(
                "\nReservation "
                        + reservation1.getId()
                        + " cancelled.");


        /*
         * ====================================================
         * STEP 13: TRY AGAIN AFTER CANCELLATION
         * ====================================================
         *
         * Table 102 is now free.
         *
         * Therefore customer 3 can book again.
         */

        Reservation reservation3 =
                reservationService.createReservation(
                        customer3.getId(),
                        restaurant.getId(),
                        4,
                        startTime,
                        endTime);


        System.out.println(
                "\n========== RESERVATION 3 ==========");

        printReservation(
                reservation3,
                customer3);
    }


    /*
     * ========================================================
     * PRINT RESERVATION
     * ========================================================
     *
     * Helper method only for displaying output.
     */
    private static void printReservation(
            Reservation reservation,
            Customer customer) {

        System.out.println(
                "Reservation ID: "
                        + reservation.getId());

        System.out.println(
                "Customer: "
                        + customer.getName());

        System.out.println(
                "Restaurant ID: "
                        + reservation.getRestaurantId());

        System.out.println(
                "Table ID: "
                        + reservation.getTableId());

        System.out.println(
                "Start Time: "
                        + reservation.getStartTime());

        System.out.println(
                "End Time: "
                        + reservation.getEndTime());

        System.out.println(
                "Status: "
                        + reservation.getStatus());
    }
}