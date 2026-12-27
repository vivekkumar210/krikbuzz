package com.Krikbuzz.demo.match;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScorecardController {
    private final JdbcClient db;

    public ScorecardController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping("/api/matches/{id}/scorecard")
    public Map<String, Object> scorecard(@PathVariable String id) {
        var cur = db.sql("select game_no, innings from balls where match_id = ? order by seq desc limit 1")
                .param(id).query().listOfRows();
        if (cur.isEmpty()) return Map.of("batters", List.of(), "bowlers", List.of());
        Object game = cur.get(0).get("game_no");
        Object innings = cur.get(0).get("innings");

        var batters = db.sql("""
                select striker as name, sum(runs_bat)::int as runs,
                  (count(*) filter (where extra_type is distinct from 'WIDE'))::int as balls,
                  (count(*) filter (where runs_bat = 4))::int as fours,
                  (count(*) filter (where runs_bat = 6))::int as sixes,
                  bool_or(wicket_type is not null) as "isOut",
                  max(wicket_type) as "howOut"
                from balls where match_id = ? and game_no = ? and innings = ?
                group by striker order by min(seq)""")
                .params(id, game, innings).query().listOfRows();

        var bowlers = db.sql("""
                select bowler as name, sum(legal)::int as legal, sum(runs)::int as runs,
                  sum(wk)::int as wickets,
                  (count(*) filter (where legal = 6 and runs = 0))::int as maidens
                from (
                  select bowler, over_no,
                    count(*) filter (where extra_type is null) as legal,
                    sum(runs_bat + extra_runs) as runs,
                    count(wicket_type) as wk
                  from balls where match_id = ? and game_no = ? and innings = ?
                  group by bowler, over_no) o
                group by bowler order by min(over_no)""")
                .params(id, game, innings).query().listOfRows();

        return Map.of("batters", batters, "bowlers", bowlers);
    }
}