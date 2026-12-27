package com.Krikbuzz.demo.match;

public record Score(int runs, int wickets, String overs, double runRate) {
    public static Score of(int runs, int wickets, int legal) {
        double rate = legal == 0 ? 0 : Math.round(runs * 600.0 / legal) / 100.0;
        return new Score(runs, wickets, legal / 6 + "." + legal % 6, rate);
    }
}
