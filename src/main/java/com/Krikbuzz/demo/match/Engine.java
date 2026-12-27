package com.Krikbuzz.demo.match;

import java.util.List;
import java.util.Random;

public class Engine {
    static final String[][] SQUADS = {
            {"A. Sharma","R. Iyer","K. Nair","V. Rao","S. Khan","D. Patel","M. Singh","J. Thomas","P. Kumar","N. Yadav","T. Das"},
            {"I. Ali","H. Gill","U. Menon","B. Joshi","Y. Reddy","C. Bose","L. Verma","O. Shaikh","G. Pillai","E. Dsouza","F. Mishra"}};

    public record Delivery(Ball ball, SimState next, boolean overEnded, boolean inningsEnded) {}

    public static Delivery next(String matchId, SimState s, int maxOvers, Random random) {
        String[] batting = SQUADS[s.innings() - 1], bowling = SQUADS[2 - s.innings()];
        int overNo = s.legal() / 6 + 1, ballNo = s.legal() % 6 + 1;
        int roll = random.nextInt(100), runs = 0;
        String extra = null, wicket = null;
        if (roll < 3) extra = "WIDE";
        else if (roll < 4) extra = "NO_BALL";
        else if (roll < 8) wicket = List.of("bowled", "caught", "lbw").get(random.nextInt(3));
        else if (roll >= 95) runs = 6;
        else if (roll >= 85) runs = 4;
        else if (roll >= 84) runs = 3;
        else if (roll >= 76) runs = 2;
        else if (roll >= 43) runs = 1;

        int extraRuns = extra == null ? 0 : 1;
        int total = s.runs() + runs + extraRuns;
        int wickets = s.wickets() + (wicket == null ? 0 : 1);
        int legal = s.legal() + (extra == null ? 1 : 0);
        boolean overDone = extra == null && legal % 6 == 0;
        boolean inningsDone = wickets == 10 || legal == maxOvers * 6
                || (s.innings() == 2 && total >= s.target());

        String striker = batting[s.striker()], other = batting[s.nonStriker()];
        String bowler = bowling[6 + (overNo - 1) % 5];
        Ball ball = new Ball(matchId, s.seq() + 1, s.gameNo(), s.innings(), overNo, ballNo,
                striker, other, bowler, runs, extra, extraRuns, wicket, total, wickets, legal,
                line(bowler, striker, runs, extra, wicket));

        int on = s.striker(), off = s.nonStriker(), nextBatter = s.nextBatter();
        if (wicket != null) on = nextBatter++;
        if (runs % 2 == 1 ^ overDone) { int t = on; on = off; off = t; }

        SimState next;
        if (!inningsDone)
            next = new SimState(s.seq() + 1, s.gameNo(), s.innings(), total, wickets, legal, on, off, nextBatter, s.target());
        else if (s.innings() == 1)
            next = new SimState(s.seq() + 1, s.gameNo(), 2, 0, 0, 0, 0, 1, 2, total + 1);
        else
            next = new SimState(s.seq() + 1, s.gameNo() + 1, 1, 0, 0, 0, 0, 1, 2, 0);
        return new Delivery(ball, next, overDone || inningsDone, inningsDone);
    }

    static String line(String bowler, String batter, int runs, String extra, String wicket) {
        String what = wicket != null ? "OUT, " + wicket + "!"
                : "WIDE".equals(extra) ? "wide."
                  : "NO_BALL".equals(extra) ? "no-ball."
                    : switch (runs) { case 0 -> "no run."; case 4 -> "FOUR!"; case 6 -> "SIX!";
            default -> runs + " run(s)."; };
        return bowler + " to " + batter + ", " + what;
    }
}
