package com.Krikbuzz.demo.match;

public record SimState(long seq, int gameNo, int innings, int runs, int wickets, int legal,
                       int striker, int nonStriker, int nextBatter, int target) {
    public static SimState start() {
        return new SimState(0, 1, 1, 0, 0, 0, 0, 1, 2, 0);
    }
}
