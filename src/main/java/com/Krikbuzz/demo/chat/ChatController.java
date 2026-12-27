package com.Krikbuzz.demo.chat;

import com.Krikbuzz.demo.common.ApiException;
import com.Krikbuzz.demo.realtime.Broadcaster;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class ChatController {
    public record ChatRequest(@NotBlank @Size(max = 300) String text) {}

    private final RateLimiter limiter;
    private final ModerationService moderation;
    private final JdbcClient db;
    private final Broadcaster broadcaster;

    public ChatController(RateLimiter limiter, ModerationService moderation,
                          JdbcClient db, Broadcaster broadcaster) {
        this.limiter = limiter;
        this.moderation = moderation;
        this.db = db;
        this.broadcaster = broadcaster;
    }

    @PostMapping("/api/matches/{id}/chat")
    public Map<String, Object> post(@PathVariable String id, @Valid @RequestBody ChatRequest r,
                                    @AuthenticationPrincipal Jwt jwt) {
        long userId = Long.parseLong(jwt.getSubject());
        if (!limiter.allow(userId)) throw new ApiException(429, "Slow down: 5 messages per 10 seconds");
        if (moderation.isAbusive(r.text())) throw new ApiException(422, "Message blocked");
        db.sql("insert into chat_messages(match_id, user_id, text) values (?,?,?)")
                .params(id, userId, r.text()).update();
        Map<String, Object> msg = Map.of("type", "chat",
                "name", jwt.getClaimAsString("name"), "text", r.text());
        broadcaster.publish(id, 0, msg);
        return msg;
    }

    @GetMapping("/api/matches/{id}/chat")
    public Map<String, Object> history(@PathVariable String id) {
        return Map.of("messages", db.sql("""
                select u.name, c.text, c.created_at as "at"
                from chat_messages c join users u on u.id = c.user_id
                where c.match_id = ? order by c.id desc limit 50""")
                .param(id).query().listOfRows());
    }
}