package com.nexus.lob.engine;

import java.util.Random;

public class Demo {
    public static void main(String[] a) {
        var e = new MatchingEngine();
        e.submit(new Order(1, "INFY", Side.SELL, 9500, 40));   // Seller A
        e.submit(new Order(2, "INFY", Side.SELL, 9800, 30));   // Seller B
        e.submit(new Order(3, "INFY", Side.SELL, 10000, 50));  // Seller C
        var buy = new Order(4, "INFY", Side.BUY, 10000, 100);
        for (Trade t : e.submit(buy))
            System.out.printf("sell#%d  qty=%d  price=Rs%.2f%n", t.sellOrderId(), t.quantity(), t.price() / 100.0);
        System.out.println("buyer status=" + buy.status() + " remaining=" + buy.remaining());
        System.out.println("C still resting: " + e.book("INFY").depth(Side.SELL, 5));

        // quick throughput check (use JMH for real numbers)
        var eng = new MatchingEngine(); var r = new Random(42); int n = 1_000_000;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++)
            eng.submit(new Order(i + 1, "X", r.nextBoolean() ? Side.BUY : Side.SELL, 9900 + r.nextInt(201), 1 + r.nextInt(100)));
        double s = (System.nanoTime() - t0) / 1e9;
        System.out.printf("%d orders in %.2fs = %.0f orders/s, %d trades%n", n, s, n / s, eng.trades().size());
    }
}
