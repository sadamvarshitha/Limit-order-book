package com.nexus.lob.api;

import com.nexus.lob.engine.*;
import com.nexus.lob.persistence.*;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Matching happens in memory; results are persisted afterwards so the DB is never on the hot path. */
@Service
public class OrderService {
    private final MatchingEngine engine = new MatchingEngine();
    private final AtomicLong ids = new AtomicLong();
    private final OrderRepository orders; private final TradeRepository trades;

    public OrderService(OrderRepository o, TradeRepository t) { this.orders = o; this.trades = t; }
    public MatchingEngine engine() { return engine; }

    /** After a restart, rebuild the in-memory book from what SQLite saved, and continue the id numbers. */
    @PostConstruct
    void restore() {
        long maxId = 0;
        for (OrderEntity e : orders.findAll(Sort.by("id"))) {
            engine.restoreOrder(new Order(e.id, e.symbol, Side.valueOf(e.side), e.price, e.quantity,
                    e.remaining, OrderStatus.valueOf(e.status)));
            maxId = Math.max(maxId, e.id);
        }
        for (TradeEntity t : trades.findAll(Sort.by("id")))
            engine.restoreTrade(new Trade(t.id, t.symbol, t.price, t.quantity, t.buyOrderId, t.sellOrderId, 0));
        ids.set(maxId);
    }

    @Transactional
    public SubmitResponse submit(String symbol, Side side, long pricePaise, long qty) {
        Order o = new Order(ids.incrementAndGet(), symbol, side, pricePaise, qty);
        List<Trade> ts = engine.submit(o);
        orders.save(toEntity(o));
        for (Trade t : ts) {
            trades.save(new TradeEntity(t.id(), t.symbol(), t.price(), t.quantity(), t.buyOrderId(), t.sellOrderId()));
            engine.order(t.buyOrderId()).ifPresent(x -> orders.save(toEntity(x)));
            engine.order(t.sellOrderId()).ifPresent(x -> orders.save(toEntity(x)));
        }
        return new SubmitResponse(o.id, o.status().name(), o.remaining(), ts);
    }

    @Transactional
    public boolean cancel(long id) {
        boolean ok = engine.cancel(id);
        if (ok) engine.order(id).ifPresent(x -> orders.save(toEntity(x)));
        return ok;
    }

    private static OrderEntity toEntity(Order o) {
        return new OrderEntity(o.id, o.symbol, o.side.name(), o.price, o.quantity, o.remaining(), o.status().name());
    }
    public record SubmitResponse(long orderId, String status, long remaining, List<Trade> trades) {}
}
