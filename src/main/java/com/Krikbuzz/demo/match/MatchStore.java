package com.Krikbuzz.demo.match;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class MatchStore {
    private final JdbcClient db;
    private final JsonMapper json;

    public MatchStore(JdbcClient db, JsonMapper json) {
        this.db = db;
        this.json = json;
    }

    /** Locks the match row, so balls and predictions happen one at a time. */
    public SimState lockState(String matchId) {
        String s = db.sql("select sim_state from matches where id = ? for update")
                .param(matchId).query(String.class).single();
        return s.isEmpty() ? SimState.start() : json.readValue(s, SimState.class);
    }

    public void save(Ball ball, SimState next) {
        db.sql("""
            insert into balls(match_id, seq, game_no, innings, over_no, ball_no, striker, non_striker,
              bowler, runs_bat, extra_type, extra_runs, wicket_type, total_runs, total_wickets,
              legal_balls, commentary)
            values (:matchId, :seq, :gameNo, :innings, :overNo, :ballNo, :striker, :nonStriker,
              :bowler, :runsBat, :extraType, :extraRuns, :wicketType, :totalRuns, :totalWickets,
              :legalBalls, :commentary)""").paramSource(ball).update();
        db.sql("update matches set sim_state = ? where id = ?")
                .params(json.writeValueAsString(next), ball.matchId()).update();
    }

    public List<Ball> after(String matchId, long since) {
        return db.sql("select * from balls where match_id = ? and seq > ? order by seq")
                .params(matchId, since).query(Ball.class).list();
    }

    public List<Ball> recent(String matchId) {
        return db.sql("select * from balls where match_id = ? order by seq desc limit 30")
                .param(matchId).query(Ball.class).list();
    }
}
