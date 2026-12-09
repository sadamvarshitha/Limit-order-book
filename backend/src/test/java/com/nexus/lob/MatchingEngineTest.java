package com.nexus.lob;

import com.nexus.lob.engine.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineTest {
    MatchingEngine e = new MatchingEngine();

    @Test void briefExample_buyerMatchesAcrossThreeSellers() {
        e.submit(new Order(1, "X", Side.SELL, 9500, 40));
        e.submit(new Order(2, "X", Side.SELL, 9800, 30));
        e.submit(new Order(3, "X", Side.SELL, 10000, 50));
        Order buy = new Order(4, "X", Side.BUY, 10000, 100);
        List<Trade> t = e.submit(buy);
        assertEquals(3, t.size());
        assertEquals(40, t.get(0).quantity()); assertEquals(9500, t.get(0).price());
        assertEquals(30, t.get(1).quantity()); assertEquals(9800, t.get(1).price());
        assertEquals(30, t.get(2).quantity()); assertEquals(10000, t.get(2).price());
        assertEquals(OrderStatus.FILLED, buy.status());
        assertEquals(OrderStatus.PARTIALLY_FILLED, e.order(3).get().status());
        assertEquals(20, e.order(3).get().remaining());
    }
    @Test void timePriorityWithinSamePrice() {
        e.submit(new Order(1, "X", Side.SELL, 100, 10));
        e.submit(new Order(2, "X", Side.SELL, 100, 10));
        List<Trade> t = e.submit(new Order(3, "X", Side.BUY, 100, 10));
        assertEquals(1, t.get(0).sellOrderId());
    }
    @Test void partialFillLeavesRestingRemainder() {
        e.submit(new Order(1, "X", Side.SELL, 100, 5));
        Order b = new Order(2, "X", Side.BUY, 100, 8);
        e.submit(b);
        assertEquals(3, b.remaining());
        assertEquals(OrderStatus.PARTIALLY_FILLED, b.status());
        assertEquals(100, e.book("X").bestBid().getAsLong());
    }
    @Test void noMatchWhenPricesDontCross() {
        e.submit(new Order(1, "X", Side.SELL, 101, 5));
        assertTrue(e.submit(new Order(2, "X", Side.BUY, 100, 5)).isEmpty());
        assertEquals(1, e.spread("X").getAsLong());
    }
    @Test void cancelRemovesOrderFromBook() {
        e.submit(new Order(1, "X", Side.BUY, 100, 5));
        assertTrue(e.cancel(1));
        assertEquals(OrderStatus.CANCELLED, e.order(1).get().status());
        assertTrue(e.book("X").bestBid().isEmpty());
        assertFalse(e.cancel(1));
    }
    @Test void volumeConservation() {
        var r = new java.util.Random(1);
        long submittedBuy = 0, submittedSell = 0;
        for (int i = 1; i <= 5000; i++) {
            Side s = r.nextBoolean() ? Side.BUY : Side.SELL; long q = 1 + r.nextInt(50);
            e.submit(new Order(i, "X", s, 95 + r.nextInt(10), q));
        }
        long tradedQty = e.trades().stream().mapToLong(Trade::quantity).sum();
        assertEquals(tradedQty, e.totalVolume());
        for (Trade t : e.trades()) assertTrue(t.quantity() > 0);
        // book never left crossed
        var b = e.book("X");
        if (b.bestBid().isPresent() && b.bestAsk().isPresent()) assertTrue(b.bestBid().getAsLong() < b.bestAsk().getAsLong());
    }
    @Test void restoredOrdersKeepPriorityAndMatchAgain() {
        // simulate a restart: only the saved rows are loaded back into a fresh engine
        var fresh = new MatchingEngine();
        fresh.restoreOrder(new Order(1, "X", Side.SELL, 100, 10, 4, OrderStatus.PARTIALLY_FILLED));
        fresh.restoreOrder(new Order(2, "X", Side.SELL, 100, 10, 10, OrderStatus.PENDING));
        fresh.restoreOrder(new Order(3, "X", Side.BUY, 90, 5, 5, OrderStatus.CANCELLED));   // cancelled: must not rest
        fresh.restoreTrade(new Trade(7, "X", 100, 6, 9, 1, 0));
        assertEquals(6, fresh.totalVolume());
        assertTrue(fresh.book("X").bestBid().isEmpty());
        List<Trade> t = fresh.submit(new Order(4, "X", Side.BUY, 100, 6));
        assertEquals(1, t.get(0).sellOrderId());      // order 1 is still first in line
        assertEquals(4, t.get(0).quantity());
        assertEquals(2, t.get(1).sellOrderId());
        assertEquals(8, t.get(0).id());               // trade ids continue after the saved ones
    }
}
