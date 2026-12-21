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

    // --- 1.3.13: choosing how to join (wish of the pack author, 21.12.2026) ---

    static final UUID JOINER = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    static final UUID MEMBER = UUID.fromString("00000000-0000-0000-0000-00000000000d");

    /** A team (owner and one member) with quests 1 and 2 done, and a joiner with quests 1 and 3 done. */
    static TeamData[] teams() {
        TeamData shared = team(OWNER, "Owner");
        shared.members.add(MEMBER);
        shared.memberNames.put(MEMBER, "Member");
        shared.completed.put(1L, 500L);
        shared.completed.put(2L, 600L);
        shared.progress.put(10L, 3L);
        shared.markClaimed(OWNER, 100L, false);
        shared.markClaimed(MEMBER, 100L, false);
        shared.markClaimed(OWNER, 200L, true);
        TeamData own = team(JOINER, "Joiner");
        own.completed.put(1L, 100L);
        own.completed.put(3L, 700L);
        own.progress.put(10L, 7L);
        own.progress.put(12L, 4L);
        own.markClaimed(JOINER, 101L, false);
        own.markClaimed(JOINER, 201L, true);
        own.gotBook.add(JOINER);
        return new TeamData[]{shared, own};
    }

    @Test
    void thereIsOnlyAChoiceWhenTheJoinerBringsSomethingNew() {
        TeamData shared = team(OWNER, "Owner");
        shared.completed.put(1L, 500L);
        shared.completed.put(2L, 600L);
        shared.progress.put(10L, 5L);
        TeamData nothing = team(JOINER, "Joiner");
        assertFalse(shared.lacksProgressOf(nothing), "a new player has nothing to choose");
        TeamData less = team(JOINER, "Joiner");
        less.completed.put(1L, 100L);
        less.progress.put(10L, 5L);
        assertFalse(shared.lacksProgressOf(less), "less than the team: joining changes nothing");
        TeamData quest = team(JOINER, "Joiner");
        quest.completed.put(3L, 100L);
        assertTrue(shared.lacksProgressOf(quest), "a quest the team has not done");
        TeamData task = team(JOINER, "Joiner");
        task.progress.put(10L, 6L);
        assertTrue(shared.lacksProgressOf(task), "a task further along");
        assertTrue(task.lacksProgressOf(shared), "the other way round the team brings more");
    }

    @Test
    void combineIsTheMergeOf1312() {
        TeamData[] a = teams();
        TeamData[] b = teams();
        a[0].join(a[1], JOINER, JoinMode.COMBINE);
        b[0].mergeFrom(b[1], JOINER);
        assertEquals(b[0].completed, a[0].completed);
        assertEquals(b[0].progress, a[0].progress);
        assertEquals(b[0].claimed, a[0].claimed);
        assertEquals(b[0].teamClaimed, a[0].teamClaimed);
        assertEquals(Set.of(1L, 2L, 3L), a[0].completed.keySet());
    }

    @Test
    void takingTheTeamsProgressDropsOnlyTheJoinersQuests() {
        TeamData[] t = teams();
        TeamData shared = t[0];
        shared.join(t[1], JOINER, JoinMode.TEAM);
        assertEquals(Set.of(1L, 2L), shared.completed.keySet(), "quest 3, only done by the joiner, is not done");
        assertEquals(500L, shared.completed.get(1L), "the team's times stay");
        assertEquals(3L, shared.progress.get(10L), "the team's task progress stays");
        assertEquals(0L, shared.progress.get(12L));
        assertTrue(shared.isRewardClaimed(JOINER, 101L, false), "what the joiner claimed stays claimed (no second time)");
        assertFalse(shared.isRewardClaimed(OWNER, 201L, true), "the team rewards of the joiner's old team are not this team's");
        assertTrue(shared.isRewardClaimed(OWNER, 200L, true));
        assertTrue(shared.gotBook.contains(JOINER));
    }

    @Test
    void keepingMineReplacesTheTeamsProgressButNotWhatWasClaimed() {
        TeamData[] t = teams();
        TeamData shared = t[0];
        shared.join(t[1], JOINER, JoinMode.MINE);
        assertEquals(Set.of(1L, 3L), shared.completed.keySet(), "the team now has the joiner's quests, not quest 2");
        assertEquals(100L, shared.completed.get(1L));
        assertEquals(7L, shared.progress.get(10L));
        assertEquals(4L, shared.progress.get(12L));
        assertTrue(shared.isRewardClaimed(OWNER, 100L, false), "the members' claimed rewards stay claimed");
        assertTrue(shared.isRewardClaimed(MEMBER, 100L, false));
        assertTrue(shared.isRewardClaimed(JOINER, 101L, false));
        assertTrue(shared.isRewardClaimed(OWNER, 200L, true), "team rewards of both teams stay claimed");
        assertTrue(shared.isRewardClaimed(OWNER, 201L, true));
    }

    @Test
    void startingOverClearsTheProgressButNotWhatWasClaimed() {
        TeamData[] t = teams();
        TeamData shared = t[0];
        shared.join(t[1], JOINER, JoinMode.FRESH);
        assertTrue(shared.completed.isEmpty());
        assertTrue(shared.progress.isEmpty());
        assertTrue(shared.isRewardClaimed(OWNER, 100L, false), "claimed rewards cannot be claimed a second time");
        assertTrue(shared.isRewardClaimed(MEMBER, 100L, false));
        assertTrue(shared.isRewardClaimed(JOINER, 101L, false));
        assertTrue(shared.isRewardClaimed(OWNER, 200L, true));
        assertTrue(shared.isRewardClaimed(OWNER, 201L, true));
        assertTrue(shared.gotBook.contains(JOINER));
        assertEquals(2, shared.members.size(), "joining itself is done by the command");
    }

    @Test
    void theChoicesHaveFixedNamesAndOnlyTwoNeedTheOwner() {
        assertEquals(JoinMode.COMBINE, JoinMode.byId("combine"));
        assertEquals(JoinMode.TEAM, JoinMode.byId("team"));
        assertEquals(JoinMode.MINE, JoinMode.byId("mine"));
        assertEquals(JoinMode.FRESH, JoinMode.byId("fresh"));
        assertEquals(null, JoinMode.byId("merge"));
        assertFalse(JoinMode.COMBINE.replacesTeamProgress());
        assertFalse(JoinMode.TEAM.replacesTeamProgress());
        assertTrue(JoinMode.MINE.replacesTeamProgress());
        assertTrue(JoinMode.FRESH.replacesTeamProgress());
    }
}
