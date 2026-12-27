package com.Krikbuzz.demo.match;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Simulator {
    private final MatchService matches;

    @Value("${sim.enabled}")
    private boolean enabled;

    public Simulator(MatchService matches) {
        this.matches = matches;
    }

    @Scheduled(fixedRateString = "${sim.ball-ms}")
    public void tick() {
        if (enabled) matches.bowl("demo");
    }
}