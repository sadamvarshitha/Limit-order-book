package com.nexus.lob.api;

import com.nexus.lob.engine.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api") @CrossOrigin
public class OrderController {
    private final OrderService svc;
    public OrderController(OrderService svc) { this.svc = svc; }

    public record OrderRequest(String symbol, Side side, double price, long quantity) {}

    @PostMapping("/orders")
    public OrderService.SubmitResponse submit(@RequestBody OrderRequest r) {
        return svc.submit(r.symbol(), r.side(), Math.round(r.price() * 100), r.quantity());
    }
    @DeleteMapping("/orders/{id}")
    public ResponseEntity<Void> cancel(@PathVariable long id) {
        return svc.cancel(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
    @GetMapping("/orders/{id}")
    public ResponseEntity<Map<String, Object>> order(@PathVariable long id) {
        return svc.engine().order(id).map(o -> ResponseEntity.ok(Map.<String, Object>of(
                "id", o.id, "symbol", o.symbol, "side", o.side, "price", o.price / 100.0,
                "quantity", o.quantity, "remaining", o.remaining(), "status", o.status())))
                .orElse(ResponseEntity.notFound().build());
    }
    @GetMapping("/book/{symbol}")
    public Map<String, Object> book(@PathVariable String symbol, @RequestParam(defaultValue = "10") int levels) {
        var b = svc.engine().book(symbol);
        return Map.of("bids", b.depth(Side.BUY, levels), "asks", b.depth(Side.SELL, levels));
    }
    @GetMapping("/stats/{symbol}")
    public Map<String, Object> stats(@PathVariable String symbol) {
        var e = svc.engine(); var b = e.book(symbol);
        Map<String, Object> m = new LinkedHashMap<>();
        b.bestBid().ifPresent(v -> m.put("bestBid", v / 100.0));
        b.bestAsk().ifPresent(v -> m.put("bestAsk", v / 100.0));
        e.spread(symbol).ifPresent(v -> m.put("spread", v / 100.0));
        e.midPrice(symbol).ifPresent(v -> m.put("midPrice", v / 100.0));
        m.put("totalVolume", e.totalVolume());
        return m;
    }
    @GetMapping("/trades")
    public List<Trade> trades() { return svc.engine().trades(); }
}
