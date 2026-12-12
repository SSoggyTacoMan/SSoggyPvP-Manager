package org.SSoggy.SSoggyPvP.manager;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardManagerTest {

    @Test
    void testBuildLinesNormalState() {
        List<String> lines = ScoreboardManager.buildLines(true, false, "Debt", 0, 3500, 7200, 0);

        assertEquals("§7PvP: §a§lON", lines.get(0));
        assertTrue(lines.stream().anyMatch(l -> l.contains("§7Next forced: §f58m 20s")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("§7Playtime: §f2h 0s")));
        assertFalse(lines.stream().anyMatch(l -> l.contains("Forced")));
        assertFalse(lines.stream().anyMatch(l -> l.contains("Debt")));
        assertFalse(lines.stream().anyMatch(l -> l.contains("Combat")));
    }

    @Test
    void testBuildLinesForcedWithDebtAndCombat() {
        List<String> lines = ScoreboardManager.buildLines(false, true, "Zone", 95, 0, 100, 7);

        assertEquals("§7PvP: §c§lOFF", lines.get(0));
        assertTrue(lines.stream().anyMatch(l -> l.equals("§7Forced: §c§lZone")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("§7Debt: §f1m 35s")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("§7Combat: §c7s")));
        // no "next forced" line while already forced
        assertFalse(lines.stream().anyMatch(l -> l.contains("Next forced")));
    }

    @Test
    void testBuildLinesDebtReasonWhenNotInZone() {
        List<String> lines = ScoreboardManager.buildLines(true, true, "Debt", 10, 0, 0, 0);
        assertTrue(lines.stream().anyMatch(l -> l.equals("§7Forced: §c§lDebt")));
    }
}
