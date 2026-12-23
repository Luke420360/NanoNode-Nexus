package com.example.nanonodenexus.Components;

/** Eine Nebelzelle, deren Deckkraft weich auf ihren Zielwert zuläuft. */
class FoWCell {

    private double alpha;

    FoWCell(double alpha) {
        this.alpha = alpha;
    }

    /** @return true, solange sich die Zelle noch verändert */
    boolean approach(double target, double step) {
        if (Math.abs(target - alpha) < 0.004) {
            alpha = target;
            return false;
        }
        alpha += Math.max(-step, Math.min(step, target - alpha));
        return true;
    }

    double getAlpha() {
        return alpha;
    }
}
