package com.nexus.lob.engine;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Single-writer engine: every mutation is synchronized, so the books never see concurrent writes. */
public final class MatchingEngine {
    private final Map<String, OrderBook> books = new HashMap<>();
    private final Map<Long, Order> allOrders = new HashMap<>();   // order history / status lookup
    private final List<Trade> tradeHistory = new ArrayList<>();
    private final AtomicLong tradeSeq = new AtomicLong();
    private long volume;

    public synchronized List<Trade> submit(Order o) {
        if (allOrders.putIfAbsent(o.id, o) != null) throw new IllegalArgumentException("duplicate order id " + o.id);
        List<Trade> trades = books.computeIfAbsent(o.symbol, s -> new OrderBook()).add(o, tradeSeq);
        tradeHistory.addAll(trades);
        for (Trade t : trades) volume += t.quantity();
        return trades;
    }

    /** Reload one saved order. Call in id order so time priority is kept. */
    public synchronized void restoreOrder(Order o) {
        allOrders.put(o.id, o);
        boolean open = o.remaining() > 0 && (o.status() == OrderStatus.PENDING || o.status() == OrderStatus.PARTIALLY_FILLED);
        if (open) books.computeIfAbsent(o.symbol, s -> new OrderBook()).rest(o);
    }

    /** Reload one saved trade into the history and volume. */
    public synchronized void restoreTrade(Trade t) {
        tradeHistory.add(t);
        volume += t.quantity();
        tradeSeq.accumulateAndGet(t.id(), Math::max);
    }

    public synchronized boolean cancel(long orderId) {
        Order o = allOrders.get(orderId);
        return o != null && books.get(o.symbol).cancel(orderId);
    }

    public synchronized Optional<Order> order(long id) { return Optional.ofNullable(allOrders.get(id)); }
    public synchronized List<Trade> trades() { return List.copyOf(tradeHistory); }
    public synchronized long totalVolume() { return volume; }
    public synchronized OrderBook book(String symbol) { return books.computeIfAbsent(symbol, s -> new OrderBook()); }

    public synchronized OptionalLong spread(String symbol) {
        var b = book(symbol);
        return (b.bestBid().isPresent() && b.bestAsk().isPresent())
                ? OptionalLong.of(b.bestAsk().getAsLong() - b.bestBid().getAsLong()) : OptionalLong.empty();
    }
    public synchronized OptionalDouble midPrice(String symbol) {
        var b = book(symbol);
        return (b.bestBid().isPresent() && b.bestAsk().isPresent())
                ? OptionalDouble.of((b.bestBid().getAsLong() + b.bestAsk().getAsLong()) / 2.0) : OptionalDouble.empty();
    }
}
