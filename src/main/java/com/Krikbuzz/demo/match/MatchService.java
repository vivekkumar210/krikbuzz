package com.Krikbuzz.demo.match;

import java.util.Random;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MatchService {
    private final MatchStore store;
    private final TransactionTemplate tx;
    private final Random random = new Random();

    @Value("${sim.overs}")
    private int overs;

    public MatchService(MatchStore store, TransactionTemplate tx) {
        this.store = store;
        this.tx = tx;
    }

    // synchronized + TransactionTemplate: the commit happens before this method returns
    public synchronized Ball bowl(String matchId) {
        Engine.Delivery d = tx.execute(status -> {
            SimState state = store.lockState(matchId);
            Engine.Delivery next = Engine.next(matchId, state, overs, random);
            store.save(next.ball(), next.next());
            return next;
        });
        return d.ball();
    }
}