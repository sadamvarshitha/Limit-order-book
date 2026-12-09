package com.nexus.lob.engine;
public final class Order {
    public final long id;
    public final String symbol;
    public final Side side;
    public final long price;      // paise
    public final long quantity;
    private long remaining;
    private OrderStatus status = OrderStatus.PENDING;

    public Order(long id, String symbol, Side side, long price, long quantity) {
        if (price <= 0 || quantity <= 0) throw new IllegalArgumentException("price and quantity must be > 0");
        this.id = id; this.symbol = symbol; this.side = side; this.price = price;
        this.quantity = quantity; this.remaining = quantity;
    }
    /** Used when reloading a saved order from the database after a restart. */
    public Order(long id, String symbol, Side side, long price, long quantity, long remaining, OrderStatus status) {
        this(id, symbol, side, price, quantity);
        this.remaining = remaining; this.status = status;
    }
    public long remaining() { return remaining; }
    public OrderStatus status() { return status; }
    void fill(long qty) {
        remaining -= qty;
        status = remaining == 0 ? OrderStatus.FILLED : OrderStatus.PARTIALLY_FILLED;
    }
    void cancel() { status = OrderStatus.CANCELLED; }
}
