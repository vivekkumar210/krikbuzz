package com.Krikbuzz.demo.prediction;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {
    public record Request(int innings, int over, String bucket) {}

    private final PredictionService predictions;

    public PredictionController(PredictionService predictions) {
        this.predictions = predictions;
    }

    @PostMapping("/predictions")
    public Map<String, String> predict(@PathVariable String id, @RequestBody Request r,
                                       @AuthenticationPrincipal Jwt jwt) {
        predictions.predict(Long.parseLong(jwt.getSubject()), id, r.innings(), r.over(), r.bucket());
        return Map.of("status", "saved");
    }

    @GetMapping("/leaderboard")
    public Map<String, Object> leaderboard(@PathVariable String id) {
        return Map.of("leaderboard", predictions.leaderboard(id));
    }
}