package com.nexus.lob.persistence;
import jakarta.persistence.*;
@Entity @Table(name = "trades", indexes = @Index(columnList = "symbol"))
public class TradeEntity {
    @Id public Long id;
    public String symbol; public long price; public long quantity;
    public long buyOrderId; public long sellOrderId;
    protected TradeEntity() {}
    public TradeEntity(long id, String symbol, long price, long quantity, long buy, long sell) {
        this.id = id; this.symbol = symbol; this.price = price; this.quantity = quantity;
        this.buyOrderId = buy; this.sellOrderId = sell;
    }
}
