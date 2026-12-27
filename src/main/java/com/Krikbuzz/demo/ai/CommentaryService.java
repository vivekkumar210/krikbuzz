package com.Krikbuzz.demo.ai;

import com.Krikbuzz.demo.match.Ball;
import com.Krikbuzz.demo.realtime.Broadcaster;
import com.Krikbuzz.demo.realtime.MatchHub;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {
    private static final Logger log = LoggerFactory.getLogger(CommentaryService.class);

    private final LlmClient llm;
    private final JdbcClient db;
    private final Broadcaster broadcaster;
    private final MatchHub hub;
    private final BlockingQueue<Ball> queue = new LinkedBlockingQueue<>(100);
    private final Map<String, String> cache = new ConcurrentHashMap<>();   // basic line -> AI line

    public CommentaryService(LlmClient llm, JdbcClient db, Broadcaster broadcaster, MatchHub hub) {
        this.llm = llm;
        this.db = db;
        this.broadcaster = broadcaster;
        this.hub = hub;
    }

    public void offer(Ball b) {   // never blocks
        if (hub.hasViewers(b.matchId())) queue.offer(b);
    }

    @Scheduled(fixedDelayString = "${llm.commentary-every-ms}")
    public void flush() {
        List<Ball> batch = new ArrayList<>();
        queue.drainTo(batch, 10);
        List<String> missing = batch.stream().map(Ball::commentary).distinct()
                .filter(line -> !cache.containsKey(line)).toList();
        if (!missing.isEmpty()) write(missing);
        for (Ball b : batch) {
            String text = cache.get(b.commentary());
            if (text == null) continue;   // keep the basic line
            db.sql("update balls set commentary = ? where match_id = ? and seq = ?")
                    .params(text, b.matchId(), b.seq()).update();
            broadcaster.publish(b.matchId(), 0,
                    Map.of("type", "commentary", "ballSeq", b.seq(), "text", text));
        }
    }

    private void write(List<String> lines) {
        String numbered = IntStream.range(0, lines.size())
                .mapToObj(i -> (i + 1) + "|" + lines.get(i)).collect(Collectors.joining("\n"));
        try {
            llm.complete("""
                    You are a cricket commentator. For each input line "number|event",
                    reply "number|one lively sentence". Use only the names and outcome given.
                    Never add scores or statistics.""", numbered)
                    .lines().forEach(reply -> {
                        String[] part = reply.split("[|]", 2);
                        if (part.length != 2 || !part[0].trim().matches("[0-9]{1,2}")) return;
                        int i = Integer.parseInt(part[0].trim()) - 1;
                        if (i >= 0 && i < lines.size()) cache.put(lines.get(i), part[1].trim());
                    });
        } catch (Exception e) {
            log.warn("Commentary skipped: {}", e.getMessage());
        }
    }
}