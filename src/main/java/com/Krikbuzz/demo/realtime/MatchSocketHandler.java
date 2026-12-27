package com.Krikbuzz.demo.realtime;

import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class MatchSocketHandler extends TextWebSocketHandler {
    private final MatchHub hub;

    public MatchSocketHandler(MatchHub hub) {
        this.hub = hub;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        var q = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        String matchId = q.getFirst("matchId");
        if (matchId == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        long since = Long.parseLong(Objects.requireNonNullElse(q.getFirst("since"), "0"));
        session.getAttributes().put("matchId", matchId);
        hub.join(matchId, since, session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = (String) session.getAttributes().get("matchId");
        if (matchId != null) hub.leave(matchId, session.getId());
    }
}