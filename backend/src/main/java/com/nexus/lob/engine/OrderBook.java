package com.nexus.lob.engine;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** One book per symbol. Price-time priority: best price first, FIFO within a price level. */
public final class OrderBook {
    private final TreeMap<Long, ArrayDeque<Order>> bids = new TreeMap<>(Comparator.reverseOrder());
    private final TreeMap<Long, ArrayDeque<Order>> asks = new TreeMap<>();
    private final Map<Long, Order> byId = new HashMap<>();

    List<Trade> add(Order o, AtomicLong tradeSeq) {
        List<Trade> trades = new ArrayList<>();
        var opposite = o.side == Side.BUY ? asks : bids;
        while (o.remaining() > 0 && !opposite.isEmpty()) {
            var best = opposite.firstEntry();
            long p = best.getKey();
            boolean crosses = o.side == Side.BUY ? p <= o.price : p >= o.price;
            if (!crosses) break;
            var queue = best.getValue();
            while (o.remaining() > 0 && !queue.isEmpty()) {
                Order rest = queue.peekFirst();
                long qty = Math.min(o.remaining(), rest.remaining());
                o.fill(qty); rest.fill(qty);
                long buy = o.side == Side.BUY ? o.id : rest.id;
                long sell = o.side == Side.BUY ? rest.id : o.id;
                trades.add(new Trade(tradeSeq.incrementAndGet(), o.symbol, p, qty, buy, sell, System.nanoTime()));
                if (rest.remaining() == 0) { queue.pollFirst(); byId.remove(rest.id); }
            }
            if (queue.isEmpty()) opposite.remove(p);
        }
        if (o.remaining() > 0) {
            (o.side == Side.BUY ? bids : asks).computeIfAbsent(o.price, k -> new ArrayDeque<>()).addLast(o);
            byId.put(o.id, o);
        }
        return trades;
    }

    /** Put a saved order straight back in the book (no matching). Used only when restoring after a restart. */
    void rest(Order o) {
        (o.side == Side.BUY ? bids : asks).computeIfAbsent(o.price, k -> new ArrayDeque<>()).addLast(o);
        byId.put(o.id, o);
    }

    boolean cancel(long orderId) {
        Order o = byId.remove(orderId);
        if (o == null) return false;
        var side = o.side == Side.BUY ? bids : asks;
        var q = side.get(o.price);
        q.remove(o);                       // O(n) within one price level; fine for this scope
        if (q.isEmpty()) side.remove(o.price);
        o.cancel();
        return true;
    }

    public OptionalLong bestBid() { return bids.isEmpty() ? OptionalLong.empty() : OptionalLong.of(bids.firstKey()); }
    public OptionalLong bestAsk() { return asks.isEmpty() ? OptionalLong.empty() : OptionalLong.of(asks.firstKey()); }

    /** Market depth: price -> total resting quantity, best levels first. */
    public LinkedHashMap<Long, Long> depth(Side side, int levels) {
        var m = new LinkedHashMap<Long, Long>();
        for (var e : (side == Side.BUY ? bids : asks).entrySet()) {
            if (m.size() >= levels) break;
            m.put(e.getKey(), e.getValue().stream().mapToLong(Order::remaining).sum());
        }
        return m;
    }
}
