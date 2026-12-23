package com.example.nanonodenexus;

import com.example.nanonodenexus.data.CampaignData;
import com.example.nanonodenexus.data.LineData;
import com.example.nanonodenexus.data.MissionData;

import java.util.List;
import java.util.Optional;

import static com.almasb.fxgl.dsl.FXGL.getAssetLoader;

/** Zehn Missionen in fünf Sektoren. Danach geht es ohne Handlung endlos weiter. Texte: assets/campaign/campaign.json. */
public final class Campaign {

    public static final int MISSIONS = 10;
    private static final int MISSIONS_PER_SECTOR = 2;

    private static CampaignData data;

    private Campaign() {
    }

    private static CampaignData data() {
        if (data == null) data = getAssetLoader().loadJSON("campaign/campaign.json", CampaignData.class).orElseThrow();
        return data;
    }

    /** Leer im Endlosmodus. */
    public static Optional<MissionData> mission(int level) {
        return level <= MISSIONS ? Optional.of(data().missions().get(level - 1)) : Optional.empty();
    }

    public static LineData overmindLine() {
        return data().overmind();
    }

    public static List<LineData> epilogue() {
        return data().epilogue();
    }

    public static boolean isFinale(int level) {
        return level == MISSIONS;
    }

    /** Sektor eines Levels, 0 bis 4. Im Endlosmodus beginnt die Reihe von vorn. */
    public static int sector(int level) {
        return (level - 1) / MISSIONS_PER_SECTOR % 5;
    }
}
