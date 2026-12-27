package com.Krikbuzz.demo.realtime;

public interface Broadcaster {
    void publish(String matchId, long ballSeq, Object message);
}