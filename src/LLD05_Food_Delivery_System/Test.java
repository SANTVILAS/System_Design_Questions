package LLD05_Food_Delivery_System;

/*Functional Requirement
What can customer do?
  1. Browse restaurants and menu items
  2. Place an order with item selection
  3. Track the order status by customer
  4. Make payments cash on delivery/Online
  5. Provide rating/feedback
  6.customer can cancel order/refund
  7.ETA

What can restaurant do?
  1. Add/update menu items
  2. Accept/decline orders
  3. Update order status
What can partner do?
  1. Register as a restaurant partner
  2. Manage their restaurant profile
  3. View order details
  4. Update order status
  5. Cancel orders/refunds
What happens to payment?

Do we need tracking?

Do we need cancellation?

System can assign delivery partner



   */



/*Now Identify Entity

  classes
* Customer
* Restaurant
* Delivery Partner
* Order
* Menu Item
* Payment
*
*

Enums

 Order status
 Partner Status

 Interface

 AssignmentStrategy



* */

/*identify Verbs*

PLACE -> CONFIRMATION-> PREPARING->READY->ASSIGNI-->PICK-UP->OUT_OF_DELIVEY->DELIVERY

 */
/*
One important improvement to your coding approach

        You previously said:

        "I am facing in writing code."

        So don't start by trying to implement the complete system.

        Practice in four rounds.

        Round 1 — 10 minutes

        Only write:

        Classes
        Relationships
        Enums
        Round 2 — 15 minutes

        Add:

        Fields
        Constructors
        Getters
        Round 3 — 20 minutes

        Implement only:

        Place order
        Restaurant accepts
        Restaurant prepares
        Restaurant ready
        Partner assignment
        Pickup
        Delivery
        Round 4 — 15 minutes

        Add:

        Strategy
        Payment
        ETA
        Cancellation
        Edge cases

        This is much better than trying to reproduce the entire implementation from memory.

        The original design also treats edge cases such as no available partners, partner going offline, restaurant closure, payment failure and duplicate order submission as separate concerns after the core implementation.

        Your target should be:

        Understand the flow → write pseudocode → convert pseudocode to Java.

        Not:

        Memorize Java code.*/


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


/*
===========================================================
1. ENUMS
===========================================================
*/
enum OrderStatus {
    PLACED,
    CONFIRMED,
    PREPARING,
    READY,
    ASSIGNED,
    PICKED_UP,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED,
    DELIVERY_FAILED;

    public boolean isTerminal() {
        return this == DELIVERED
                || this == CANCELLED
                || this == DELIVERY_FAILED;
    }

    public boolean canTransitionTo(OrderStatus next) {

        switch (this) {

            case PLACED:
                return next == CONFIRMED
                        || next == CANCELLED;

            case CONFIRMED:
                return next == PREPARING
                        || next == CANCELLED;

            case PREPARING:
                return next == READY
                        || next == CANCELLED;

            case READY:
                return next == ASSIGNED
                        || next == PICKED_UP;

            case ASSIGNED:
                return next == PICKED_UP
                        || next == READY;

            case PICKED_UP:
                return next == OUT_FOR_DELIVERY;

            case OUT_FOR_DELIVERY:
                return next == DELIVERED
                        || next == DELIVERY_FAILED;

            default:
                return false;
        }
    }
}

enum PartnerStatus {
    OFFLINE,
    AVAILABLE,
    ASSIGNED,
    BUSY,
    ONLINE
}


enum PaymentMethod {
    ONLINE,
    COD
}


enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}


 /*
===========================================================
2. LOCATION
===========================================================
*/

class Location {

    private double latitude;
    private double longitude;

    public Location(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double distanceTo(Location other) {

        double latDiff = latitude - other.latitude;
        double lonDiff = longitude - other.longitude;

        /*
         * Simplified distance calculation for interview.
         *
         * In production:
         * Google Maps / Mapbox / routing service would be used.
         */

        return Math.sqrt(
                latDiff * latDiff +
                        lonDiff * lonDiff
        );
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public String toString() {
        return "(" + latitude + ", " + longitude + ")";
    }
}


/*
===========================================================
3. ADDRESS
===========================================================
*/

class Address {

    private String addressLine;
    private Location location;

    public Address(String addressLine, Location location) {
        this.addressLine = addressLine;
        this.location = location;
    }

    public Location getLocation() {
        return location;
    }

    public String getAddressLine() {
        return addressLine;
    }

    @Override
    public String toString() {
        return addressLine;
    }
}

/*
===========================================================
4. CUSTOMER
===========================================================
*/

class Customer {

    private String id;
    private String name;
    private String phone;

    private List<Address> addresses = new ArrayList<>();

    public Customer(
            String id,
            String name,
            String phone) {

        this.id = id;
        this.name = name;
        this.phone = phone;
    }

    public void addAddress(Address address) {
        addresses.add(address);
    }

    public void placeOrder() {
        System.out.println(
                name + " is placing an order"
        );
    }

    public void cancelOrder(String orderId) {
        System.out.println(
                name + " requested cancellation of order "
                        + orderId
        );
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}



/*
===========================================================
5. MENU ITEM
===========================================================
*/

class MenuItem {

    private String id;
    private String name;
    private double price;

    public MenuItem(
            String id,
            String name,
            double price) {

        this.id = id;
        this.name = name;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }
}







/*
===========================================================
6. RESTAURANT
===========================================================
*/

class Restaurant {

    private String id;
    private String name;

    private Location location;

    private boolean open;

    private int averagePreparationTime;

    private List<MenuItem> menu = new ArrayList<>();

    public Restaurant(
            String id,
            String name,
            Location location,
            int averagePreparationTime) {

        this.id = id;
        this.name = name;
        this.location = location;
        this.averagePreparationTime =
                averagePreparationTime;

        this.open = true;
    }

   // Adds an item to the restaurant's menu
    public void addItem(MenuItem item) {
        menu.add(item);
    }

  // Checks if the restaurant has a specific menu item
    public boolean hasMenuItem(String itemId) {
        for (MenuItem item : menu) {
            if (item.getId().equals(itemId)) {
                return true;
            }
        }
        return false;
    }

    // or

    public boolean hasMenuItem1(String itemId) {
       return menu.stream().anyMatch(item -> item.getId().equals(itemId));
    }


 // Restaurantt will accept orders
     public void acceptOrder(Order order){

         System.out.println("Restaurant " + name + " is accepting order " + order.getOrderId());
         order.updateStatus(OrderStatus.ACCEPTED);
    }


    //
    public void startPreparing(Order order){

        System.out.println("Restaurant " + name + " is starting to prepare the order."+order.getOrderId());

        order.updateStatus(OrderStatus.PREPARING);
    }


    //
    public void markReady(Order order) {

        System.out.println(
                "Restaurant marked order READY "
                        + order.getId()
        );

        order.updateStatus(OrderStatus.READY);
    }


    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }

    public boolean isOpen() {
        return open;
    }

    public int getAveragePreparationTime() {
        return averagePreparationTime;
    }

}

/*
===========================================================
7. ORDER ITEM
===========================================================
*/

class OrderItem {

    private MenuItem menuItem;

    private int quantity;

    private String specialInstructions;

    public OrderItem(
            MenuItem menuItem,
            int quantity) {

        this.menuItem = menuItem;
        this.quantity = quantity;
    }

    public double getTotalPrice() {

        return menuItem.getPrice() * quantity;
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public int getQuantity() {
        return quantity;
    }
}




/*
===========================================================
8. DELIVERY PARTNER
===========================================================
*/

class DeliveryPartner{
    private String id;
    private String name;

    private Location currentLocation;

    private PartnerStatus status;

    private double rating;

    private Order currentOrder;

    public DeliveryPartner(
            String id,
            String name,
            Location currentLocation,
            double rating) {

        this.id = id;
        this.name = name;
        this.currentLocation = currentLocation;
        this.rating = rating;

        this.status = PartnerStatus.OFFLINE;
    }

    public void goOnline(){
        status = PartnerStatus.ONLINE;
        System.out.println(
                name + " is now AVAILABLE"
        );
    }


    public void goOffline() {

        status = PartnerStatus.OFFLINE;

        System.out.println(
                name + " is now OFFLINE"
        );
    }

    public void acceptOrder(Order order) {

        if (status != PartnerStatus.AVAILABLE) {
            throw new RuntimeException(
                    "Partner is not available"
            );
        }

        currentOrder = order;

        status = PartnerStatus.ASSIGNED;

        order.assignPartner(this);

        System.out.println(
                name + " accepted order "
                        + order.getId()
        );
    }




    public void updateLocation(Location location) {

        this.currentLocation = location;
    }


    public void rejectOrder(Order order) {

        System.out.println(
                name + " rejected order "
                        + order.getId()
        );
    }

    public void pickupOrder(Order order) {

        if (currentOrder != order) {
            throw new RuntimeException(
                    "This order is not assigned to partner"
            );
        }

        status = PartnerStatus.BUSY;

        order.updateStatus(
                OrderStatus.PICKED_UP
        );

        order.updateStatus(
                OrderStatus.OUT_FOR_DELIVERY
        );

        System.out.println(
                name + " picked up order "
                        + order.getId()
        );
    }


    public void deliverOrder(Order order) {

        if (currentOrder != order) {
            throw new RuntimeException(
                    "This order is not assigned to partner"
            );
        }

        order.updateStatus(
                OrderStatus.DELIVERED
        );

        status = PartnerStatus.AVAILABLE;

        currentOrder = null;

        System.out.println(
                name + " delivered order "
                        + order.getId()
        );
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Location getCurrentLocation() {
        return currentLocation;
    }

    public PartnerStatus getStatus() {
        return status;
    }

    public double getRating() {
        return rating;
    }

}


/*
===========================================================
9. ORDER
===========================================================
*/

class Order{
    private String id;

    private Customer customer;

    private Restaurant restaurant;

    private DeliveryPartner partner;

    private List<OrderItem> items =
            new ArrayList<>();

    private OrderStatus status;

    private Address deliveryAddress;

    private double subtotal;

    private double deliveryFee;

    private double tax;

    private double totalAmount;

    private PaymentMethod paymentMethod;

    private LocalDateTime placedAt;

    private LocalDateTime deliveredAt;

    public Order(
            String id,
            Customer customer,
            Restaurant restaurant,
            Address deliveryAddress,
            PaymentMethod paymentMethod) {

        this.id = id;
        this.customer = customer;
        this.restaurant = restaurant;
        this.deliveryAddress = deliveryAddress;
        this.paymentMethod = paymentMethod;

        this.status = OrderStatus.PLACED;

        this.placedAt = LocalDateTime.now();
    }


/*
 Add Item
*/
    public void addItem(OrderItem item){
        items.add(item);
    }

    /*
     * Calculate total
     */
    public void calculateTotal() {

        subtotal = items.stream()
                .mapToDouble(
                        OrderItem::getTotalPrice
                )
                .sum();

        deliveryFee = calculateDeliveryFee();

        tax = subtotal * 0.05;

        totalAmount =
                subtotal
                        + deliveryFee
                        + tax;
    }


    private double calculateDeliveryFee() {

        double distance =
                restaurant
                        .getLocation()
                        .distanceTo(
                                deliveryAddress.getLocation()
                        );

        double baseFee = 40;

        double perKmFee = 10;

        return baseFee
                + distance * perKmFee;
    }


    /*
     * State transition
     */
    public void updateStatus(OrderStatus newStatus) {

        if (!status.canTransitionTo(newStatus)) {

            throw new IllegalStateException(
                    "Invalid transition: "
                            + status
                            + " -> "
                            + newStatus
            );
        }

        status = newStatus;

        System.out.println(
                "Order "
                        + id
                        + " status changed to "
                        + status
        );

        if (newStatus == OrderStatus.DELIVERED) {

            deliveredAt =
                    LocalDateTime.now();
        }
    }

    /*
     * Assign delivery partner
     */
    public void assignPartner(
            DeliveryPartner partner) {

        this.partner = partner;

        if (status == OrderStatus.READY) {

            updateStatus(
                    OrderStatus.ASSIGNED
            );
        }
    }


    /*
     * Can customer cancel?
     */
    public boolean canCancel() {

        return status == OrderStatus.PLACED
                || status == OrderStatus.CONFIRMED
                || status == OrderStatus.PREPARING;
    }


    /*
     * Cancel order
     */
    public void cancel() {

        if (!canCancel()) {

            throw new IllegalStateException(
                    "Order cannot be cancelled in "
                            + status
                            + " state"
            );
        }

        updateStatus(
                OrderStatus.CANCELLED
        );
    }


    public String getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public DeliveryPartner getPartner() {
        return partner;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

}









public class
Test {

}
