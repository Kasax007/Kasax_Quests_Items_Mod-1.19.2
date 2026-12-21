package net.kasax.questsicons.progress;

/**
 * How a player joins a quest team when they bring progress the team does not have ({@code /quests team join <player>
 * <choice>}). Up to 1.3.12 there was no choice: 1.3.12 always combined, earlier versions dropped the joiner's progress.
 */
public enum JoinMode {
    /** Keep both: every quest done by the player or by the team counts as done. */
    COMBINE("combine", false),
    /** The player takes over the team's progress; quests only they had done count as not done. */
    TEAM("team", false),
    /** The team takes over the player's progress instead of its own; the team owner has to agree. */
    MINE("mine", true),
    /** The player and the team start the quests over (claimed rewards stay claimed); the team owner has to agree. */
    FRESH("fresh", true);

    private final String id;
    private final boolean replacesTeamProgress;

    JoinMode(String id, boolean replacesTeamProgress) {
        this.id = id;
        this.replacesTeamProgress = replacesTeamProgress;
    }

    /** The word in the command and in the translation keys. */
    public String id() {
        return id;
    }

    /** Whether the team loses progress it has (then the team owner has to agree). */
    public boolean replacesTeamProgress() {
        return replacesTeamProgress;
    }

    public static JoinMode byId(String id) {
        for (JoinMode m : values()) {
            if (m.id.equals(id)) return m;
        }
        return null;
    }
}
