package com.nexus.lob;

import com.nexus.lob.engine.*;
import org.openjdk.jmh.annotations.*;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode({Mode.Throughput, Mode.AverageTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1) @Measurement(iterations = 5, time = 2) @Fork(1)
public class MatchingEngineBenchmark {
    MatchingEngine engine; Random rnd; long id;

    @Setup(Level.Iteration) public void setup() { engine = new MatchingEngine(); rnd = new Random(42); id = 0; }

    @Benchmark public int submitRandomOrder() {
        return engine.submit(new Order(++id, "X", rnd.nextBoolean() ? Side.BUY : Side.SELL,
                9900 + rnd.nextInt(201), 1 + rnd.nextInt(100))).size();
    }
    public static void main(String[] a) throws Exception { org.openjdk.jmh.Main.main(a); }
}
