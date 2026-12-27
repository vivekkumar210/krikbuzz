package com.Krikbuzz.demo.realtime;

import com.Krikbuzz.demo.match.Ball;
import com.Krikbuzz.demo.match.MatchStore;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.json.JsonMapper;

@Component
public class MatchHub {
    private final MatchStore store;
    private final JsonMapper json;
    private final Map<String, Map<String, Client>> rooms = new ConcurrentHashMap<>();

    public MatchHub(MatchStore store, JsonMapper json) {
        this.store = store;
        this.json = json;
    }

    public void join(String matchId, long since, WebSocketSession raw) {
        Client client = new Client(new ConcurrentWebSocketSessionDecorator(raw, 5_000, 512 * 1024), since);
        room(matchId).put(raw.getId(), client);      // 1. start buffering live messages
        List<Ball> missed = store.after(matchId, since);  // 2. read what was missed
        client.goLive(missed);                        // 3. missed, then buffered, then live
    }

    public void leave(String matchId, String sessionId) {
        room(matchId).remove(sessionId);
    }

    public boolean hasViewers(String matchId) {
        return !room(matchId).isEmpty();
    }

    public void deliver(String matchId, long ballSeq, String payload) {
        room(matchId).values().forEach(c -> c.onLive(new Msg(ballSeq, payload)));
    }

    private Map<String, Client> room(String id) {
        return rooms.computeIfAbsent(id, k -> new ConcurrentHashMap<>());
    }

    record Msg(long ballSeq, String payload) {}

    private class Client {
        private final WebSocketSession session;
        private final List<Msg> buffer = new ArrayList<>();
        private long lastSeq;
        private boolean live;

        Client(WebSocketSession session, long since) {
            this.session = session;
            this.lastSeq = since;
        }

        synchronized void onLive(Msg m) {
            if (live) write(m); else buffer.add(m);
        }

        synchronized void goLive(List<Ball> missed) {
            missed.forEach(b -> write(new Msg(b.seq(), json.writeValueAsString(b))));
            buffer.forEach(this::write);
            buffer.clear();
            live = true;
        }

        private void write(Msg m) {
            if (m.ballSeq() > 0) {
                if (m.ballSeq() <= lastSeq) return;   // already sent
                lastSeq = m.ballSeq();
            }
            try {
                session.sendMessage(new TextMessage(m.payload()));
            } catch (Exception e) {
                try { session.close(); } catch (IOException ignored) {}
            }
        }
    }
}