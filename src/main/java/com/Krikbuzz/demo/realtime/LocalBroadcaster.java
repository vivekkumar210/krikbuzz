package com.Krikbuzz.demo.realtime;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("!redis")
public class LocalBroadcaster implements Broadcaster {
    private final MatchHub hub;
    private final JsonMapper json;

    public LocalBroadcaster(MatchHub hub, JsonMapper json) {
        this.hub = hub;
        this.json = json;
    }

    @Override
    public void publish(String matchId, long ballSeq, Object message) {
        hub.deliver(matchId, ballSeq, json.writeValueAsString(message));
    }
}