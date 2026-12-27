package com.Krikbuzz.demo.match;

import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final JdbcClient db;
    private final MatchStore store;
    private final MatchService service;

    public MatchController(JdbcClient db, MatchStore store, MatchService service) {
        this.db = db;
        this.store = store;
        this.service = service;
    }

    @GetMapping
    public Map<String, Object> list() {
        return Map.of("matches", db.sql("select id, team_a, team_b from matches").query().listOfRows());
    }

    @GetMapping("/{id}")
    public Map<String, Object> snapshot(@PathVariable String id) {
        var recent = store.recent(id);
        return Map.of("recentBalls", recent, "lastSeq", recent.isEmpty() ? 0 : recent.get(0).seq());
    }

    @GetMapping("/{id}/balls")
    public Map<String, Object> balls(@PathVariable String id,
                                     @RequestParam(defaultValue = "0") long since) {
        return Map.of("balls", store.after(id, since));
    }

    @PostMapping("/{id}/simulate")
    public Ball simulate(@PathVariable String id) {
        return service.bowl(id);
    }
}