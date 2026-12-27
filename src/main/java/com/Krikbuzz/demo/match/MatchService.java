package com.Krikbuzz.demo.match;

import java.util.Map;
import java.util.Random;

import com.Krikbuzz.demo.ai.CommentaryService;
import com.Krikbuzz.demo.prediction.PredictionService;
import com.Krikbuzz.demo.realtime.Broadcaster;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MatchService {
    private final MatchStore store;
    private final TransactionTemplate tx;
    private final Random random = new Random();
    private final Broadcaster broadcaster;
    private final PredictionService predictions;
    private final CommentaryService commentary;

    @Value("${sim.overs}")
    private int overs;

    public MatchService(MatchStore store, TransactionTemplate tx, Broadcaster broadcaster, PredictionService predictions,CommentaryService commentary) {
        this.store = store;
        this.tx = tx;
        this.broadcaster = broadcaster;
        this.predictions = predictions;
        this.commentary = commentary;
    }

    // synchronized + TransactionTemplate: the commit happens before this method returns
    public synchronized Ball bowl(String matchId) {
        Engine.Delivery d = tx.execute(status -> {
            SimState state = store.lockState(matchId);
            Engine.Delivery next = Engine.next(matchId, state, overs, random);
            store.save(next.ball(), next.next());
            if (next.overEnded()) predictions.score(next.ball());
            return next;
        });
        broadcaster.publish(matchId, d.ball().seq(), d.ball());
        if (d.overEnded())
            broadcaster.publish(matchId, 0,
                    Map.of("type", "leaderboard", "rows", predictions.leaderboard(matchId)));
        commentary.offer(d.ball());
        return d.ball();
    }
}