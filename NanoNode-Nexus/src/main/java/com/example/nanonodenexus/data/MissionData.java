package com.example.nanonodenexus.data;

import com.example.nanonodenexus.Objective;

import java.util.List;

/** Texte und Nebenziel einer Mission der Kampagne. */
public record MissionData(
        String title,
        Objective objective,
        List<LineData> briefing,
        LineData found,
        LineData alarm,
        LineData boss
) {
}
