package net.kasax.questsicons.progress;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Quest teams keep progress when players join or leave (Discord, 21.12.2026: joining dropped the joiner's progress). */
class TeamDataTest {
    static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID WIFE = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    static TeamData team(UUID owner, String name) {
        TeamData t = new TeamData(UUID.randomUUID(), name, owner);
        t.members.add(owner);
        t.memberNames.put(owner, name);
        return t;
    }

    @Test
    void joiningAddsTheJoinersProgressToTheTeam() {
        TeamData shared = team(OWNER, "Owner");
        shared.completed.put(1L, 500L);          // both did quest 1, the owner later
        shared.completed.put(2L, 600L);          // only the owner did quest 2
        shared.progress.put(10L, 3L);
        shared.progress.put(11L, 9L);
        shared.markClaimed(OWNER, 100L, false);
        shared.markClaimed(OWNER, 200L, true);

        TeamData own = team(WIFE, "Wife");
        own.completed.put(1L, 100L);
        own.completed.put(3L, 700L);             // only she did quest 3
        own.progress.put(10L, 7L);               // she got further on task 10
        own.progress.put(11L, 2L);               // the owner got further on task 11
        own.progress.put(12L, 4L);
        own.markClaimed(WIFE, 101L, false);
        own.markClaimed(WIFE, 201L, true);
        own.gotBook.add(WIFE);

        shared.mergeFrom(own, WIFE);

        assertEquals(Set.of(1L, 2L, 3L), shared.completed.keySet());
        assertEquals(100L, shared.completed.get(1L), "the earlier completion time is kept");
        assertEquals(7L, shared.progress.get(10L), "each task keeps the higher progress");
        assertEquals(9L, shared.progress.get(11L));
        assertEquals(4L, shared.progress.get(12L));
        assertTrue(shared.isRewardClaimed(WIFE, 101L, false), "her claimed rewards stay claimed");
        assertFalse(shared.isRewardClaimed(OWNER, 101L, false), "the owner can still claim his own copy");
        assertTrue(shared.isRewardClaimed(OWNER, 100L, false));
        assertTrue(shared.isRewardClaimed(OWNER, 201L, true), "a team reward she claimed is not given twice");
        assertTrue(shared.isRewardClaimed(WIFE, 200L, true));
        assertTrue(shared.gotBook.contains(WIFE));
    }

    @Test
    void joiningWithNothingDoneChangesNothing() {
        TeamData shared = team(OWNER, "Owner");
        shared.completed.put(1L, 5L);
        shared.progress.put(10L, 3L);
        shared.mergeFrom(team(WIFE, "Wife"), WIFE);
        assertEquals(Set.of(1L), shared.completed.keySet());
        assertEquals(3L, shared.progress.get(10L));
        assertFalse(shared.claimed.containsKey(WIFE), "no empty claimed set for her");
    }

    @Test
    void leavingKeepsACopyOfTheProgressMadeTogether() {
        TeamData shared = team(OWNER, "Owner");
        shared.members.add(WIFE);
        shared.memberNames.put(WIFE, "Wife");
        shared.completed.put(1L, 5L);
        shared.progress.put(10L, 3L);
        shared.markClaimed(WIFE, 101L, false);
        shared.markClaimed(OWNER, 100L, false);
        shared.markClaimed(WIFE, 201L, true);

        TeamData own = shared.copyFor(WIFE, "Wife");

        assertNotEquals(shared.id, own.id);
        assertEquals(WIFE, own.owner);
        assertEquals(Set.of(WIFE), own.members);
        assertEquals(Set.of(1L), own.completed.keySet());
        assertEquals(3L, own.progress.get(10L));
        assertTrue(own.isRewardClaimed(WIFE, 101L, false));
        assertFalse(own.claimed.containsKey(OWNER), "only her own claims go with her");
        assertTrue(own.isRewardClaimed(WIFE, 201L, true));
        assertTrue(own.gotBook.contains(WIFE), "no second free book");

        own.completed.put(2L, 9L);                // a separate copy from now on
        own.claimed.get(WIFE).add(102L);
        assertFalse(shared.completed.containsKey(2L));
        assertFalse(shared.isRewardClaimed(WIFE, 102L, false));
    }

    @Test
    void theCopySurvivesSavingAndLoading() {
        TeamData shared = team(OWNER, "Owner");
        shared.completed.put(42L, 7L);
        shared.progress.put(43L, 2L);
        shared.markClaimed(WIFE, 44L, false);
        TeamData own = shared.copyFor(WIFE, "Wife");
        TeamData back = TeamData.read(own.write());
        assertEquals(own.id, back.id);
        assertEquals(Set.of(42L), back.completed.keySet());
        assertEquals(2L, back.progress.get(43L));
        assertEquals(new LongOpenHashSet(new long[]{44L}), back.claimed.get(WIFE));
    }
}
