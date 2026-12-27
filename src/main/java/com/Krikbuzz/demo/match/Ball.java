package com.Krikbuzz.demo.match;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Ball(String matchId, long seq, int gameNo, int innings,
                   @JsonProperty("over") int overNo, @JsonProperty("ball") int ballNo,
                   String striker, String nonStriker, String bowler,
                   int runsBat, String extraType, int extraRuns, String wicketType,
                   int totalRuns, int totalWickets, int legalBalls, String commentary) {

    @JsonProperty("type")
    public String type() { return "ball"; }

    @JsonProperty("score")
    public Score score() { return Score.of(totalRuns, totalWickets, legalBalls); }
}
