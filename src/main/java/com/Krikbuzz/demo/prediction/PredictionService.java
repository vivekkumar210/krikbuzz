package com.Krikbuzz.demo.prediction;

import com.Krikbuzz.demo.common.ApiException;
import com.Krikbuzz.demo.match.Ball;
import com.Krikbuzz.demo.match.MatchStore;
import com.Krikbuzz.demo.match.SimState;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PredictionService {
    static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final JdbcClient db;
    private final MatchStore store;

    @Value("${sim.overs}")
    private int maxOvers;

    public PredictionService(JdbcClient db, MatchStore store) {
        this.db = db;
        this.store = store;
    }

    @Transactional
    public void predict(long userId, String matchId, int innings, int over, String bucket) {
        int index = BUCKETS.indexOf(bucket);
        if (index < 0 || innings < 1 || innings > 2 || over < 1 || over > maxOvers)
            throw new ApiException(400, "Invalid prediction");
        SimState now = store.lockState(matchId);
        int started = db.sql("select count(*) from balls where match_id=? and game_no=? and innings=? and over_no=?")
                .params(matchId, now.gameNo(), innings, over).query(Integer.class).single();
        if (started > 0 || innings < now.innings()) throw new ApiException(409, "This over is locked");
        try {
            db.sql("insert into predictions(user_id, match_id, game_no, innings, over_no, bucket) values (?,?,?,?,?,?)")
                    .params(userId, matchId, now.gameNo(), innings, over, index).update();
        } catch (DuplicateKeyException e) {
            throw new ApiException(409, "You already predicted this over");
        }
    }

    /** Runs inside the transaction of the over's last ball. */
    public void score(Ball last) {
        int runs = db.sql("""
                select coalesce(sum(runs_bat + extra_runs), 0) from balls
                where match_id=? and game_no=? and innings=? and over_no=?""")
                .params(last.matchId(), last.gameNo(), last.innings(), last.overNo())
                .query(Integer.class).single();
        int actual = runs <= 5 ? 0 : runs <= 10 ? 1 : 2;
        db.sql("""
                update predictions
                set points = case when bucket = ? then 10 when abs(bucket - ?) = 1 then 3 else 0 end
                where match_id=? and game_no=? and innings=? and over_no=?""")
                .params(actual, actual, last.matchId(), last.gameNo(), last.innings(), last.overNo())
                .update();
    }

    public List<Map<String, Object>> leaderboard(String matchId) {
        return db.sql("""
                select u.id as "userId", u.name, sum(p.points) as points
                from predictions p join users u on u.id = p.user_id
                where p.match_id = ? and p.points is not null
                group by u.id, u.name order by points desc, u.name limit 20""")
                .param(matchId).query().listOfRows();
    }
}