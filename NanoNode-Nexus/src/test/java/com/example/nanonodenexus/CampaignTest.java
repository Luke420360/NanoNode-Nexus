package com.example.nanonodenexus;

import com.example.nanonodenexus.data.CampaignData;
import com.example.nanonodenexus.data.LineData;
import com.example.nanonodenexus.data.MissionData;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CampaignTest {

    @Test
    void everyMissionIsCompleteAndEverySpeakerHasAPortrait() throws IOException {
        // Jackson kommt nur über FXGL mit, das Modul muss es zum Testen erst lesen dürfen
        getClass().getModule().addReads(ModuleLayer.boot().findModule("com.fasterxml.jackson.databind").orElseThrow());
        CampaignData data = new ObjectMapper().readValue(getClass().getResource("/assets/campaign/campaign.json"), CampaignData.class);
        assertEquals(Campaign.MISSIONS, data.missions().size());

        List<LineData> lines = new ArrayList<>(data.epilogue());
        lines.add(data.overmind());
        for (MissionData mission : data.missions()) {
            assertNotNull(mission.objective());
            assertFalse(mission.title().isBlank());
            assertFalse(mission.briefing().isEmpty());
            lines.addAll(mission.briefing());
            lines.addAll(List.of(mission.found(), mission.alarm(), mission.boss()));
        }
        for (LineData line : lines) {
            assertFalse(line.text().isBlank());
            assertNotNull(getClass().getResource("/assets/textures/portraits/" + line.speaker().toLowerCase() + ".png"), line.speaker());
        }
    }

    @Test
    void sectorsChangeEveryTwoLevelsAndRepeatAfterTheFinale() {
        assertEquals(Theme.forLevel(1), Theme.forLevel(2));
        assertNotEquals(Theme.forLevel(2), Theme.forLevel(3));
        assertEquals(Theme.forLevel(1), Theme.forLevel(11));
        for (int level = 1; level <= 30; level++) assertTrue(Theme.forLevel(level).boss.isBoss());
    }

    @Test
    void linksOnlyHelpTheRightTower() {
        assertTrue(Synergy.SHATTER.applies(TowerType.RAIL, TowerType.CRYO));
        assertFalse(Synergy.SHATTER.applies(TowerType.CRYO, TowerType.RAIL));
        assertEquals(List.of(Synergy.SHATTER), Synergy.between(TowerType.CRYO, TowerType.RAIL));
        assertTrue(Synergy.BULWARK.applies(TowerType.EMP, TowerType.REPAIR));
        assertFalse(Synergy.BULWARK.applies(TowerType.REPAIR, TowerType.REPAIR));
        assertTrue(Synergy.between(TowerType.EMP, TowerType.EMP).isEmpty());
        for (TowerType type : TowerType.values()) assertFalse(Synergy.of(type).isEmpty(), type + " hat keine Kombo");
    }

    @Test
    void missionStatsComeBackUnchanged() {
        MissionStats stats = new MissionStats();
        stats.caches = 2;
        stats.towersLost = 1;
        stats.hacks = 4;
        stats.mostLinks = 6;
        stats.lowestCorePercent = 35;
        assertEquals("2,1,4,6,35", stats.serialize());
        assertEquals(stats.serialize(), MissionStats.deserialize(stats.serialize()).serialize());
    }

    @Test
    void wallsCanBeMovedAndCutOffCellsAreNoticed() {
        NexusMaze maze = new NexusMaze(6, 6, new Random(4), 0.2);
        assertTrue(maze.isConnected());
        maze.setWall(new Point(0, 0), new Point(1, 0), true);
        maze.setWall(new Point(0, 0), new Point(0, 1), true);
        assertFalse(maze.isConnected());
        maze.setWall(new Point(0, 0), new Point(0, 1), false);
        assertTrue(maze.isOpen(0, 0, 0, 1));
        assertTrue(maze.isOpen(0, 1, 0, 0));
        assertFalse(maze.isOpen(0, 0, 1, 0));
    }
}
