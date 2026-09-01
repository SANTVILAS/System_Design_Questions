package LLD07_Order_Management_System;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// ============================================================
// ORDER MANAGEMENT SYSTEM
// ============================================================
// Demonstrates:
// 1. Order creation
// 2. Inventory management
// 3. Optimistic locking
// 4. Idempotency
// 5. Strategy Design Pattern
// 6. Observer Design Pattern
// 7. Order state management
// 8. Payment
// 9. Notification
//
// Single-file implementation for interview explanation.
// ============================================================


// ============================================================
// ENUMS
// ============================================================

enum OrderStatus {
    CREATED,
    PAYMENT_PENDING,
    PAID,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED
}

enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED
}


// ============================================================
// PRODUCT
// ============================================================

class Product {

    private final String productId;
    private final String name;
    private final double price;

    public Product(String productId, String name, double price) {
        this.productId = productId;
        this.name = name;
        this.price = price;
    }

    public String getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

}


// ============================================================
// ORDER ITEM
// ============================================================

class OrderItem {

    private final Product product;

    private final int quantity;

    // Important:
    // Store price at the time of order.
    // Product price may change later.
    private final double priceAtPurchase;

    public OrderItem(Product product, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        this.product = product;
        this.quantity = quantity;
        this.priceAtPurchase = product.getPrice();
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getTotalPrice() {
        return priceAtPurchase * quantity;
    }

    @Override
    public String toString() {
        return product.getName()
                + " x "
                + quantity
                + " = "
                + priceAtPurchase * quantity;
    }
}


// ============================================================
// ORDER
// ============================================================

class Order {

    private final String orderId;

    private final String customerId;

    private final List<OrderItem> items;

    private OrderStatus status;

    private final double totalAmount;

    // Version is used for optimistic locking.
    private long version;

    public Order(
            String orderId,
            String customerId,
            List<OrderItem> items
    ) {

        this.orderId = orderId;
        this.customerId = customerId;
        this.items = new ArrayList<>(items);

        this.totalAmount = calculateTotal();

        this.status = OrderStatus.CREATED;

        this.version = 0;
    }

    private double calculateTotal() {

        double total = 0;

        for (OrderItem item : items) {
            total += item.getTotalPrice();
        }

        return total;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    // --------------------------------------------------------
    // Order State Machine
    // --------------------------------------------------------

    public synchronized void moveTo(OrderStatus newStatus) {

        if (!isValidTransition(this.status, newStatus)) {

            throw new IllegalStateException(
                    "Invalid transition: "
                            + this.status
                            + " -> "
                            + newStatus
            );
        }

        this.status = newStatus;

        this.version++;
    }

    private boolean isValidTransition(
            OrderStatus current,
            OrderStatus next
    ) {

        switch (current) {

            case CREATED:
                return next == OrderStatus.PAYMENT_PENDING
                        || next == OrderStatus.CANCELLED;

            case PAYMENT_PENDING:
                return next == OrderStatus.PAID
                        || next == OrderStatus.CANCELLED;

            case PAID:
                return next == OrderStatus.PROCESSING
                        || next == OrderStatus.CANCELLED;

            case PROCESSING:
                return next == OrderStatus.SHIPPED
                        || next == OrderStatus.CANCELLED;

            case SHIPPED:
                return next == OrderStatus.DELIVERED;

            case DELIVERED:
                return false;

            case CANCELLED:
                return false;

            default:
                return false;
        }
    }

    @Override
    public String toString() {

        return "Order{" +
                "orderId='" + orderId + '\'' +
                ", customerId='" + customerId + '\'' +
                ", status=" + status +
                ", totalAmount=" + totalAmount +
                ", version=" + version +
                '}';
    }
}


// ============================================================
// INVENTORY
// ============================================================

class Inventory {

    private final String productId;

    private int quantity;

    // Optimistic locking version.
    private long version;

    public Inventory(String productId, int quantity) {

        this.productId = productId;
        this.quantity = quantity;
        this.version = 0;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getVersion() {
        return version;
    }

    // --------------------------------------------------------
    // Optimistic Locking
    // --------------------------------------------------------
    //
    // Update succeeds only if the version supplied by caller
    // is still the current version.
    //
    // Example:
    //
    // Thread A reads version = 5
    // Thread B reads version = 5
    //
    // A updates:
    // version 5 -> 6 SUCCESS
    //
    // B updates using version 5:
    // version is now 6 -> FAIL
    //
    // --------------------------------------------------------

    public synchronized boolean reserve(
            int requestedQuantity,
            long expectedVersion
    ) {

        if (this.version != expectedVersion) {
            return false;
        }

        if (this.quantity < requestedQuantity) {
            return false;
        }

        this.quantity -= requestedQuantity;

        this.version++;

        return true;
    }

    public synchronized void release(int quantityToRelease) {

        this.quantity += quantityToRelease;

        this.version++;
    }

    @Override
    public String toString() {

        return "Inventory{" +
                "productId='" + productId + '\'' +
                ", quantity=" + quantity +
                ", version=" + version +
                '}';
    }
}


// ============================================================
// INVENTORY SERVICE
// ============================================================

class InventoryService {

    private final Map<String, Inventory> inventoryMap =
            new ConcurrentHashMap<>();

    public void addInventory(
            String productId,
            int quantity
    ) {

        inventoryMap.put(
                productId,
                new Inventory(productId, quantity)
        );
    }

    public Inventory getInventory(String productId) {

        Inventory inventory = inventoryMap.get(productId);

        if (inventory == null) {
            throw new RuntimeException(
                    "Inventory not found for product "
                            + productId
            );
        }

        return inventory;
    }

    // --------------------------------------------------------
    // Optimistic Locking Reservation
    // --------------------------------------------------------

    public boolean reserveInventory(
            String productId,
            int quantity
    ) {

        Inventory inventory = getInventory(productId);

        int maxRetries = 3;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {

            long currentVersion = inventory.getVersion();

            boolean success = inventory.reserve(
                    quantity,
                    currentVersion
            );

            if (success) {

                System.out.println(
                        "Inventory reserved: "
                                + productId
                                + ", quantity="
                                + quantity
                );

                return true;
            }

            System.out.println(
                    "Optimistic locking conflict. Retry "
                            + attempt
            );
        }

        return false;
    }

    public void releaseInventory(
            String productId,
            int quantity
    ) {

        Inventory inventory = getInventory(productId);

        inventory.release(quantity);

        System.out.println(
                "Inventory released: "
                        + productId
                        + ", quantity="
                        + quantity
        );
    }
}


// ============================================================
// PAYMENT
// ============================================================

class Payment {

    private final String paymentId;

    private final String orderId;

    private final double amount;

    private PaymentStatus status;

    public Payment(
            String paymentId,
            String orderId,
            double amount
    ) {

        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount;
        this.status = PaymentStatus.PENDING;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public double getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}


// ============================================================
// STRATEGY DESIGN PATTERN
// ============================================================
//
// We don't want OrderService to contain:
//
// if (paymentType == CARD)
// else if (paymentType == UPI)
// else if (paymentType == WALLET)
//
// Instead, create different payment strategies.
//
// ============================================================

interface PaymentStrategy {

    Payment pay(
            String orderId,
            double amount,
            String idempotencyKey
    );
}


// ============================================================
// CARD PAYMENT STRATEGY
// ============================================================

class CardPaymentStrategy implements PaymentStrategy {

    @Override
    public Payment pay(
            String orderId,
            double amount,
            String idempotencyKey
    ) {

        System.out.println(
                "Processing CARD payment..."
        );

        Payment payment = new Payment(
                UUID.randomUUID().toString(),
                orderId,
                amount
        );

        // Simulating successful payment.
        payment.setStatus(PaymentStatus.SUCCESS);

        return payment;
    }
}


// ============================================================
// UPI PAYMENT STRATEGY
// ============================================================

class UpiPaymentStrategy implements PaymentStrategy {

    @Override
    public Payment pay(
            String orderId,
            double amount,
            String idempotencyKey
    ) {

        System.out.println(
                "Processing UPI payment..."
        );

        Payment payment = new Payment(
                UUID.randomUUID().toString(),
                orderId,
                amount
        );

        payment.setStatus(PaymentStatus.SUCCESS);

        return payment;
    }
}


// ============================================================
// PAYMENT STRATEGY FACTORY
// ============================================================

class PaymentStrategyFactory {

    public static PaymentStrategy getStrategy(
            String paymentType
    ) {

        if ("CARD".equalsIgnoreCase(paymentType)) {

            return new CardPaymentStrategy();
        }

        if ("UPI".equalsIgnoreCase(paymentType)) {

            return new UpiPaymentStrategy();
        }

        throw new IllegalArgumentException(
                "Unsupported payment type: "
                        + paymentType
        );
    }
}


// ============================================================
// OBSERVER DESIGN PATTERN
// ============================================================
//
// When order status changes:
//
// Order
//   |
//   └── notify observers
//          |
//          ├── Email
//          ├── SMS
//          └── Analytics
//
// OrderService does not need to know how notifications work.
//
// ============================================================

interface OrderObserver {

    void onOrderStatusChanged(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus
    );
}


// ============================================================
// EMAIL OBSERVER
// ============================================================

class EmailNotificationObserver
        implements OrderObserver {

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus
    ) {

        System.out.println(
                "[EMAIL] Order "
                        + order.getOrderId()
                        + " changed from "
                        + oldStatus
                        + " to "
                        + newStatus
        );
    }
}


// ============================================================
// SMS OBSERVER
// ============================================================

class SmsNotificationObserver
        implements OrderObserver {

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus
    ) {

        System.out.println(
                "[SMS] Order "
                        + order.getOrderId()
                        + " changed from "
                        + oldStatus
                        + " to "
                        + newStatus
        );
    }
}


// ============================================================
// ANALYTICS OBSERVER
// ============================================================

class AnalyticsObserver
        implements OrderObserver {

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus
    ) {

        System.out.println(
                "[ANALYTICS] Tracking order "
                        + order.getOrderId()
                        + " status="
                        + newStatus
        );
    }
}


// ============================================================
// ORDER SUBJECT
// ============================================================
//
// This class implements Observer Pattern.
//
// It maintains a list of observers.
// Whenever status changes, observers are notified.
//
// ============================================================

class OrderEventPublisher {

    private final List<OrderObserver> observers =
            new ArrayList<>();

    public void addObserver(OrderObserver observer) {

        observers.add(observer);
    }

    public void removeObserver(OrderObserver observer) {

        observers.remove(observer);
    }

    public void notifyObservers(
            Order order,
            OrderStatus oldStatus,
            OrderStatus newStatus
    ) {

        for (OrderObserver observer : observers) {

            observer.onOrderStatusChanged(
                    order,
                    oldStatus,
                    newStatus
            );
        }
    }
}


// ============================================================
// IDEMPOTENCY RECORD
// ============================================================

class IdempotencyRecord {

    private final String key;

    private final String requestHash;

    private final String orderId;

    public IdempotencyRecord(
            String key,
            String requestHash,
            String orderId
    ) {

        this.key = key;
        this.requestHash = requestHash;
        this.orderId = orderId;
    }

    public String getKey() {
        return key;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public String getOrderId() {
        return orderId;
    }
}


// ============================================================
// ORDER SERVICE
// ============================================================

class OrderService {

    private final Map<String, Order> orderMap =
            new ConcurrentHashMap<>();

    // In real application:
    // This should be a database table with UNIQUE constraint.
    private final Map<String, IdempotencyRecord>
            idempotencyMap =
            new ConcurrentHashMap<>();

    private final InventoryService inventoryService;

    private final OrderEventPublisher eventPublisher;

    public OrderService(
            InventoryService inventoryService,
            OrderEventPublisher eventPublisher
    ) {

        this.inventoryService = inventoryService;
        this.eventPublisher = eventPublisher;
    }


    // ========================================================
    // CREATE ORDER
    // ========================================================

    public synchronized Order createOrder(
            String customerId,
            List<OrderItem> items,
            String paymentType,
            String idempotencyKey
    ) {

        // ----------------------------------------------------
        // 1. Validate request
        // ----------------------------------------------------

        if (items == null || items.isEmpty()) {

            throw new IllegalArgumentException(
                    "Order must contain at least one item"
            );
        }

        if (idempotencyKey == null
                || idempotencyKey.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Idempotency key is required"
            );
        }


        // ----------------------------------------------------
        // 2. Calculate request hash
        // ----------------------------------------------------
        //
        // Same idempotency key must represent the same request.
        //
        // ----------------------------------------------------

        String requestHash =
                generateRequestHash(
                        customerId,
                        items,
                        paymentType
                );


        // ----------------------------------------------------
        // 3. Check idempotency
        // ----------------------------------------------------

        IdempotencyRecord existingRecord =
                idempotencyMap.get(idempotencyKey);

        if (existingRecord != null) {

            // Same key but different request.
            if (!existingRecord
                    .getRequestHash()
                    .equals(requestHash)) {

                throw new IllegalArgumentException(
                        "Same idempotency key used for "
                                + "different request"
                );
            }

            System.out.println(
                    "Duplicate request detected. "
                            + "Returning existing order."
            );

            return orderMap.get(
                    existingRecord.getOrderId()
            );
        }


        // ----------------------------------------------------
        // 4. Reserve inventory
        // ----------------------------------------------------

        for (OrderItem item : items) {

            boolean reserved =
                    inventoryService.reserveInventory(
                            item.getProduct().getProductId(),
                            item.getQuantity()
                    );

            if (!reserved) {

                // Release previously reserved items.
                releaseInventory(items);

                throw new RuntimeException(
                        "Unable to reserve inventory"
                );
            }
        }


        // ----------------------------------------------------
        // 5. Create order
        // ----------------------------------------------------

        String orderId =
                "ORD-" + UUID.randomUUID();

        Order order =
                new Order(
                        orderId,
                        customerId,
                        items
                );

        orderMap.put(
                orderId,
                order
        );


        // ----------------------------------------------------
        // 6. Store idempotency record
        // ----------------------------------------------------

        IdempotencyRecord record =
                new IdempotencyRecord(
                        idempotencyKey,
                        requestHash,
                        orderId
                );

        idempotencyMap.put(
                idempotencyKey,
                record
        );


        // ----------------------------------------------------
        // 7. Move order to PAYMENT_PENDING
        // ----------------------------------------------------

        changeOrderStatus(
                order,
                OrderStatus.PAYMENT_PENDING
        );


        // ----------------------------------------------------
        // 8. Payment Strategy
        // ----------------------------------------------------

        PaymentStrategy paymentStrategy =
                PaymentStrategyFactory.getStrategy(
                        paymentType
                );

        Payment payment =
                paymentStrategy.pay(
                        order.getOrderId(),
                        order.getTotalAmount(),
                        "PAY-" + idempotencyKey
                );


        // ----------------------------------------------------
        // 9. Payment result
        // ----------------------------------------------------

        if (payment.getStatus()
                == PaymentStatus.SUCCESS) {

            changeOrderStatus(
                    order,
                    OrderStatus.PAID
            );

            changeOrderStatus(
                    order,
                    OrderStatus.PROCESSING
            );

        } else {

            releaseInventory(items);

            changeOrderStatus(
                    order,
                    OrderStatus.CANCELLED
            );
        }

        return order;
    }


    // ========================================================
    // CHANGE ORDER STATUS
    // ========================================================

    public void changeOrderStatus(
            Order order,
            OrderStatus newStatus
    ) {

        OrderStatus oldStatus =
                order.getStatus();

        order.moveTo(newStatus);

        // Observer Pattern
        eventPublisher.notifyObservers(
                order,
                oldStatus,
                newStatus
        );
    }


    // ========================================================
    // CANCEL ORDER
    // ========================================================

    public synchronized void cancelOrder(
            String orderId
    ) {

        Order order = getOrder(orderId);

        OrderStatus currentStatus =
                order.getStatus();

        if (currentStatus == OrderStatus.DELIVERED
                || currentStatus == OrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Order cannot be cancelled"
            );
        }

        // Release inventory if order has not shipped.
        if (currentStatus == OrderStatus.PAID
                || currentStatus == OrderStatus.PROCESSING
                || currentStatus == OrderStatus.PAYMENT_PENDING) {

            releaseInventory(
                    order.getItems()
            );
        }

        changeOrderStatus(
                order,
                OrderStatus.CANCELLED
        );
    }


    // ========================================================
    // GET ORDER
    // ========================================================

    public Order getOrder(String orderId) {

        Order order = orderMap.get(orderId);

        if (order == null) {

            throw new RuntimeException(
                    "Order not found"
            );
        }

        return order;
    }


    // ========================================================
    // RELEASE INVENTORY
    // ========================================================

    private void releaseInventory(
            List<OrderItem> items
    ) {

        for (OrderItem item : items) {

            inventoryService.releaseInventory(
                    item.getProduct().getProductId(),
                    item.getQuantity()
            );
        }
    }


    // ========================================================
    // REQUEST HASH
    // ========================================================

    private String generateRequestHash(
            String customerId,
            List<OrderItem> items,
            String paymentType
    ) {

        StringBuilder data =
                new StringBuilder();

        data.append(customerId);
        data.append("|");
        data.append(paymentType);

        for (OrderItem item : items) {

            data.append("|")
                    .append(
                            item.getProduct()
                                    .getProductId()
                    )
                    .append(":")
                    .append(
                            item.getQuantity()
                    );
        }

        return Integer.toHexString(
                data.toString().hashCode()
        );
    }
}


// ============================================================
// MAIN
// ============================================================

public class OrderManagementSystem {

    public static void main(String[] args) {

        // ====================================================
        // 1. Create Products
        // ====================================================

        Product iphone =
                new Product(
                        "P100",
                        "iPhone",
                        70000
                );

        Product airpods =
                new Product(
                        "P200",
                        "AirPods",
                        20000
                );


        // ====================================================
        // 2. Inventory
        // ====================================================

        InventoryService inventoryService =
                new InventoryService();

        inventoryService.addInventory(
                "P100",
                2
        );

        inventoryService.addInventory(
                "P200",
                5
        );


        // ====================================================
        // 3. Observer Pattern
        // ====================================================

        OrderEventPublisher eventPublisher =
                new OrderEventPublisher();

        eventPublisher.addObserver(
                new EmailNotificationObserver()
        );

        eventPublisher.addObserver(
                new SmsNotificationObserver()
        );

        eventPublisher.addObserver(
                new AnalyticsObserver()
        );


        // ====================================================
        // 4. Order Service
        // ====================================================

        OrderService orderService =
                new OrderService(
                        inventoryService,
                        eventPublisher
                );


        // ====================================================
        // 5. Create Order
        // ====================================================

        List<OrderItem> items =
                Arrays.asList(
                        new OrderItem(
                                iphone,
                                1
                        ),
                        new OrderItem(
                                airpods,
                                1
                        )
                );


        System.out.println(
                "\n========== CREATE ORDER =========="
        );

        String idempotencyKey =
                "REQ-1001";

        Order order =
                orderService.createOrder(
                        "CUSTOMER-1",
                        items,
                        "UPI",
                        idempotencyKey
                );

        System.out.println(
                "\nCreated Order:"
        );

        System.out.println(order);


        // ====================================================
        // 6. Retry Same Request
        // ====================================================

        System.out.println(
                "\n========== RETRY SAME REQUEST =========="
        );

        Order retryOrder =
                orderService.createOrder(
                        "CUSTOMER-1",
                        items,
                        "UPI",
                        idempotencyKey
                );

        System.out.println(
                "Returned Order:"
        );

        System.out.println(retryOrder);


        // ====================================================
        // 7. Check Inventory
        // ====================================================

        System.out.println(
                "\n========== INVENTORY =========="
        );

        System.out.println(
                inventoryService.getInventory("P100")
        );

        System.out.println(
                inventoryService.getInventory("P200")
        );


        // ====================================================
        // 8. Order Lifecycle
        // ====================================================

        System.out.println(
                "\n========== ORDER LIFECYCLE =========="
        );

        orderService.changeOrderStatus(
                order,
                OrderStatus.SHIPPED
        );

        orderService.changeOrderStatus(
                order,
                OrderStatus.DELIVERED
        );

        System.out.println(order);


        // ====================================================
        // 9. Concurrency Test
        // ====================================================
        //
        // Inventory has only 2 iPhones.
        //
        // Create 5 simultaneous orders.
        //
        // Only 2 should successfully reserve inventory.
        //
        // ====================================================

        System.out.println(
                "\n========== CONCURRENCY TEST =========="
        );

        InventoryService concurrentInventory =
                new InventoryService();

        concurrentInventory.addInventory(
                "P100",
                2
        );

        Runnable task = () -> {

            try {

                boolean success =
                        concurrentInventory
                                .reserveInventory(
                                        "P100",
                                        1
                                );

                System.out.println(
                        Thread.currentThread()
                                .getName()
                                + " reservation = "
                                + success
                );

            } catch (Exception e) {

                System.out.println(
                        Thread.currentThread()
                                .getName()
                                + " failed: "
                                + e.getMessage()
                );
            }
        };


        Thread t1 =
                new Thread(task, "Customer-1");

        Thread t2 =
                new Thread(task, "Customer-2");

        Thread t3 =
                new Thread(task, "Customer-3");

        Thread t4 =
                new Thread(task, "Customer-4");

        Thread t5 =
                new Thread(task, "Customer-5");


        t1.start();
        t2.start();
        t3.start();
        t4.start();
        t5.start();


        try {

            t1.join();
            t2.join();
            t3.join();
            t4.join();
            t5.join();

        } catch (InterruptedException e) {

            Thread.currentThread()
                    .interrupt();
        }


        System.out.println(
                "\nFinal Inventory:"
        );

        System.out.println(
                concurrentInventory
                        .getInventory("P100")
        );
    }
}