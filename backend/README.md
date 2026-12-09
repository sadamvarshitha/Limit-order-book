# Limit Order Book & Matching Engine

Java 21 | Spring Boot 3 | JPA (SQLite / PostgreSQL) | JUnit 5 | JMH

## Architecture
```
 React dashboard (phase 2)  --HTTP-->  OrderController (REST)
                                            |
                                       OrderService  --persist after match-->  JPA -> SQLite (lob.db) / PostgreSQL
                                            |
                                     MatchingEngine (synchronized, single writer, in-memory)
                                            |
                          OrderBook per symbol: TreeMap<price, ArrayDeque<Order>>  (bids desc, asks asc)
                                            + HashMap<orderId, Order> for O(1) lookup
```
- Matching is price-time priority; trade price = resting order's price.
- Money is `long` paise (no floating point). API accepts rupees and converts.
- DB is off the hot path: engine matches in memory, service persists the result.
- engine/ package has zero Spring dependencies, so it is unit-testable and benchmarkable alone.

## Run
```bash
mvn test                                   # JUnit 5
mvn spring-boot:run                        # API on :8080 with SQLite (creates lob.db)
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=postgres   # PostgreSQL
mvn -q compile exec:java -Dexec.mainClass=com.nexus.lob.engine.Demo   # needs exec plugin; or run Demo from your IDE
```
PostgreSQL: `docker run -d --name lobdb -e POSTGRES_DB=lob -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:16`

## Try the brief's example (Postman or curl)
```bash
for p in "95 40" "98 30" "100 50"; do set -- $p
 curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d "{\"symbol\":\"INFY\",\"side\":\"SELL\",\"price\":$1,\"quantity\":$2}"; echo; done
curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"symbol":"INFY","side":"BUY","price":100,"quantity":100}'
curl localhost:8080/api/book/INFY ; curl localhost:8080/api/stats/INFY ; curl localhost:8080/api/trades
curl -X DELETE localhost:8080/api/orders/3
```
## Endpoints
POST /api/orders | DELETE /api/orders/{id} | GET /api/orders/{id} | GET /api/book/{symbol} | GET /api/stats/{symbol} | GET /api/trades

## Benchmarks
```bash
mvn -DskipTests package
java -cp target/classes:$(mvn -q dependency:build-classpath -Dmdep.outputFile=/dev/stdout) com.nexus.lob.MatchingEngineBenchmark
# Java Flight Recorder:
java -XX:StartFlightRecording=duration=30s,filename=lob.jfr -jar target/lob-1.0.0.jar
```
