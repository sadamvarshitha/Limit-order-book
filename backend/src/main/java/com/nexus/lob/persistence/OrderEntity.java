package com.nexus.lob.persistence;
import jakarta.persistence.*;
@Entity @Table(name = "orders", indexes = @Index(columnList = "symbol"))
public class OrderEntity {
    @Id public Long id;
    public String symbol; public String side; public long price; public long quantity;
    public long remaining; public String status;
    protected OrderEntity() {}
    public OrderEntity(long id, String symbol, String side, long price, long quantity, long remaining, String status) {
        this.id = id; this.symbol = symbol; this.side = side; this.price = price;
        this.quantity = quantity; this.remaining = remaining; this.status = status;
    }
}
