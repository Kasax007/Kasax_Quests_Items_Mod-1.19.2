package net.kasax.questsicons.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.kasax.questsicons.item.ModItems;
import net.kasax.questsicons.progress.JoinMode;
import net.kasax.questsicons.progress.QuestSavedData;
import net.kasax.questsicons.progress.TeamData;
import net.kasax.questsicons.quest.Quest;
import net.kasax.questsicons.quest.QuestObject;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** {@code /quests ...}: open the book, admin tools and simple teams. */
public final class QuestCommands {
    private QuestCommands() {
    }

    private static final SuggestionProvider<CommandSourceStack> QUESTS = (ctx, b) -> {
        QuestServer qs = QuestServer.get();
        List<String> ids = new ArrayList<>();
        if (qs != null) for (Quest q : qs.book.allQuests()) ids.add(q.idString());
        ids.add("all");
        return SharedSuggestionProvider.suggest(ids, b);
    };

    private static final SuggestionProvider<CommandSourceStack> JOIN_CHOICES = (ctx, b) ->
            SharedSuggestionProvider.suggest(Arrays.stream(JoinMode.values()).map(JoinMode::id), b);

    /** A join that replaces the team's progress, waiting for the team owner to agree (player -> request; server thread). */
    private record PendingJoin(UUID team, JoinMode mode, long until) {
    }

    private static final Map<UUID, PendingJoin> PENDING = new HashMap<>();
    private static final long ANSWER_MILLIS = 5 * 60_000L;

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> register(dispatcher));
    }

    private static QuestServer qs() {
        QuestServer q = QuestServer.get();
        if (q == null) throw new IllegalStateException("Quest server not running");
        return q;
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("quests")
                .then(Commands.literal("open").executes(c -> {
                    qs().openBook(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("reload").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
                    qs().load();
                    c.getSource().sendSuccess(() -> Component.translatable("questsicons.command.reloaded", qs().book.chapters.size()), true);
                    return 1;
                }))
                .then(Commands.literal("givebook").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("targets", EntityArgument.players()).executes(c -> {
                            for (ServerPlayer p : EntityArgument.getPlayers(c, "targets")) {
                                ItemStack s = new ItemStack(ModItems.QUEST_BOOK);
                                if (!p.getInventory().add(s)) p.drop(s, false, net.minecraft.util.Prediction.SERVER_ONLY);
                            }
                            return 1;
                        })))
                .then(Commands.literal("complete").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS)
                                .executes(c -> complete(c, List.of(c.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> complete(c, EntityArgument.getPlayers(c, "targets"))))))
                .then(Commands.literal("reset").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS)
                                .executes(c -> reset(c, List.of(c.getSource().getPlayerOrException())))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> reset(c, EntityArgument.getPlayers(c, "targets"))))))
                .then(Commands.literal("present").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("present", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Presents.ids(), b))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> present(c, EntityArgument.getPlayers(c, "targets"))))))
                .then(FtbImportCommand.node())
                .then(Commands.literal("team")
                        .then(Commands.literal("info").executes(QuestCommands::teamInfo))
                        .then(Commands.literal("create").then(Commands.argument("name", StringArgumentType.greedyString()).executes(QuestCommands::teamCreate)))
                        .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(QuestCommands::teamInvite)))
                        .then(Commands.literal("join").then(Commands.argument("owner", EntityArgument.player())
                                .executes(c -> teamJoin(c, null))
                                .then(Commands.argument("choice", StringArgumentType.word()).suggests(JOIN_CHOICES)
                                        .executes(c -> teamJoin(c, StringArgumentType.getString(c, "choice"))))))
                        .then(Commands.literal("accept").then(Commands.argument("player", EntityArgument.player()).executes(c -> teamAnswer(c, true))))
                        .then(Commands.literal("decline").then(Commands.argument("player", EntityArgument.player()).executes(c -> teamAnswer(c, false))))
                        .then(Commands.literal("leave").executes(QuestCommands::teamLeave)));
        d.register(root);
        d.register(Commands.literal("questbook").redirect(d.getRoot().getChild("quests")));
    }

    /** Gives a present of the pack options by hand, whatever day it is (e.g. to somebody who missed it). */
    private static int present(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        String id = StringArgumentType.getString(c, "present");
        if (!Presents.ids().contains(id)) {
            c.getSource().sendFailure(Component.translatable("questsicons.command.unknown_present", id));
            return 0;
        }
        int n = 0;
        for (ServerPlayer p : players) {
            if (Presents.give(p, id)) n++;
            else c.getSource().sendFailure(Component.translatable("questsicons.command.present_no_room", p.getDisplayName()));
        }
        int given = n;
        if (n > 0) c.getSource().sendSuccess(() -> Component.translatable("questsicons.command.present", id, given), true);
        return n;
    }

    private static int complete(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        String id = StringArgumentType.getString(c, "quest");
        QuestServer qs = qs();
        int n = 0;
        for (ServerPlayer p : players) {
            TeamData team = qs.team(p);
            if (id.equals("all")) {
                for (Quest q : qs.book.allQuests()) qs.forceComplete(team, q, p);
            } else {
                Quest q = qs.book.quest(QuestObject.parseId(id));
                if (q == null) {
                    c.getSource().sendFailure(Component.translatable("questsicons.command.unknown_quest", id));
                    return 0;
                }
                qs.forceComplete(team, q, p);
            }
            n++;
        }
        int done = n;
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.command.completed", done), true);
        return n;
    }

    private static int reset(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        String id = StringArgumentType.getString(c, "quest");
        QuestServer qs = qs();
        for (ServerPlayer p : players) {
            Quest q = id.equals("all") ? null : qs.book.quest(QuestObject.parseId(id));
            if (!id.equals("all") && q == null) {
                c.getSource().sendFailure(Component.translatable("questsicons.command.unknown_quest", id));
                return 0;
            }
            qs.reset(qs.team(p), q);
        }
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.command.reset", players.size()), true);
        return players.size();
    }

    private static int teamInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        TeamData t = qs().team(p);
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.info", t.name, String.join(", ", t.memberNames.values()),
                t.completed.size()).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int teamCreate(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        QuestServer qs = qs();
        QuestSavedData data = qs.data();
        TeamData current = qs.team(p);
        String name = StringArgumentType.getString(c, "name");
        if (current.owner.equals(p.getUUID())) {
            current.name = name;     // the owner renames the team; up to 1.3.11 the owner of a shared team left it here
        } else {
            leave(qs, p, current);   // a member starts an own team, with a copy of the progress made together
            TeamData t = data.teamOf(p.getUUID(), p.getGameProfile().name());
            t.name = name;
        }
        qs.markDirty(qs.team(p));
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.created", name), false);
        return 1;
    }

    private static int teamInvite(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(c, "player");
        TeamData t = qs().team(p);
        t.invites.add(target.getUUID());
        qs().data().setDirty();
        String join = "/quests team join " + p.getGameProfile().name();
        target.sendSystemMessage(Component.translatable("questsicons.team.invited", p.getDisplayName(), t.name, p.getGameProfile().name())
                .withStyle(s -> s.withColor(ChatFormatting.GOLD).withClickEvent(new ClickEvent.SuggestCommand(join))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(join)))));
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.invite_sent", target.getDisplayName()), false);
        return 1;
    }

    /**
     * {@code /quests team join <player> [choice]}: joins the team of a player who invited you. When you bring progress the
     * team does not have, you choose how (see JoinMode, wish of the pack author 21.12.2026: "zusammenführen oder neu oder
     * welcher Stand übernommen wird"); without a choice you get clickable choices. A choice that replaces the team's
     * progress waits until the team owner agrees.
     */
    private static int teamJoin(CommandContext<CommandSourceStack> c, String choice) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerPlayer inviter = EntityArgument.getPlayer(c, "owner");
        QuestServer qs = qs();
        TeamData target = qs.team(inviter);
        if (!target.invites.contains(p.getUUID())) {
            c.getSource().sendFailure(Component.translatable("questsicons.team.not_invited"));
            return 0;
        }
        TeamData current = qs.team(p);
        if (current == target) return 0;
        JoinMode mode;
        if (choice == null) {
            if (target.lacksProgressOf(current)) {
                sendChoices(p, inviter, current, target);
                return 1;
            }
            mode = null; // nothing of the player's is lost or added: just join
        } else {
            mode = JoinMode.byId(choice);
            if (mode == null) {
                c.getSource().sendFailure(Component.translatable("questsicons.team.unknown_choice", choice));
                return 0;
            }
            if (mode.replacesTeamProgress()) return askOwner(c, p, target, mode);
        }
        join(qs, p, current, target, mode);
        return 1;
    }

    /** The choices as clickable words, each with what it does when you point at it. */
    private static void sendChoices(ServerPlayer p, ServerPlayer inviter, TeamData current, TeamData target) {
        String command = "/quests team join " + inviter.getGameProfile().name() + " ";
        MutableComponent msg = Component.translatable("questsicons.team.choose", target.name, current.completed.size(),
                target.completed.size()).withStyle(ChatFormatting.GOLD);
        for (JoinMode m : JoinMode.values()) {
            msg.append(" ").append(button("questsicons.team.choice." + m.id(), command + m.id(),
                    Component.translatable("questsicons.team.choice." + m.id() + ".hint")));
        }
        p.sendSystemMessage(msg);
    }

    private static MutableComponent button(String key, String command, Component hint) {
        return Component.translatable(key).withStyle(s -> s.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(hint)));
    }

    /** Asks the team owner to agree to a join that replaces the team's progress. */
    private static int askOwner(CommandContext<CommandSourceStack> c, ServerPlayer p, TeamData target, JoinMode mode) {
        ServerPlayer owner = c.getSource().getServer().getPlayerList().getPlayer(target.owner);
        if (owner == null) {
            c.getSource().sendFailure(Component.translatable("questsicons.team.owner_offline", target.memberNames.getOrDefault(target.owner, "?")));
            return 0;
        }
        PENDING.put(p.getUUID(), new PendingJoin(target.id, mode, System.currentTimeMillis() + ANSWER_MILLIS));
        String name = p.getGameProfile().name();
        owner.sendSystemMessage(Component.translatable("questsicons.team.request." + mode.id(), p.getDisplayName(), target.name)
                .withStyle(ChatFormatting.GOLD)
                .append(" ").append(button("questsicons.team.accept", "/quests team accept " + name,
                        Component.literal("/quests team accept " + name)))
                .append(" ").append(button("questsicons.team.decline", "/quests team decline " + name,
                        Component.literal("/quests team decline " + name))));
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.asked_owner", owner.getDisplayName()), false);
        return 1;
    }

    /** {@code /quests team accept|decline <player>}: the team owner answers a join that replaces the team's progress. */
    private static int teamAnswer(CommandContext<CommandSourceStack> c, boolean accept) throws CommandSyntaxException {
        ServerPlayer owner = c.getSource().getPlayerOrException();
        ServerPlayer joiner = EntityArgument.getPlayer(c, "player");
        QuestServer qs = qs();
        TeamData team = qs.team(owner);
        PendingJoin request = PENDING.get(joiner.getUUID());
        boolean valid = request != null && request.until() >= System.currentTimeMillis() && request.team().equals(team.id)
                && team.owner.equals(owner.getUUID()) && team.invites.contains(joiner.getUUID());
        if (!valid) {
            if (request != null && request.until() < System.currentTimeMillis()) PENDING.remove(joiner.getUUID());
            c.getSource().sendFailure(Component.translatable("questsicons.team.no_request"));
            return 0;
        }
        PENDING.remove(joiner.getUUID());
        if (!accept) {
            joiner.sendSystemMessage(Component.translatable("questsicons.team.declined", owner.getDisplayName()));
            c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.declined_sent", joiner.getDisplayName()), false);
            return 1;
        }
        TeamData current = qs.team(joiner);
        if (current == team) return 0;
        join(qs, joiner, current, team, request.mode());
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.accepted", joiner.getDisplayName()), false);
        return 1;
    }

    /** Moves the player into the team; {@code mode} null: the player brings nothing new, nothing to choose. */
    private static void join(QuestServer qs, ServerPlayer p, TeamData current, TeamData target, JoinMode mode) {
        UUID u = p.getUUID();
        target.join(current, u, mode == null ? JoinMode.COMBINE : mode);
        // Only leave the old team here: leave() would also make a fresh personal team that kept the player as a
        // member, and after a restart the player ended up back in that empty team instead of the one they joined.
        removeFromTeam(qs, p, current);
        target.invites.remove(u);
        PENDING.remove(u);
        target.members.add(u);
        target.memberNames.put(u, p.getGameProfile().name());
        target.gotBook.add(u);           // they already got their book; without this the next login gave a second one
        qs.data().playerTeam.put(u, target.id);
        qs.markDirty(target);
        qs.completeTaskless(target, p);
        p.sendSystemMessage(Component.translatable(mode == null ? "questsicons.team.joined" : "questsicons.team.joined." + mode.id(), target.name));
        if (mode != null && mode.replacesTeamProgress()) {
            for (UUID member : target.members) {
                ServerPlayer other = member.equals(u) ? null : p.level().getServer().getPlayerList().getPlayer(member);
                if (other != null) other.sendSystemMessage(Component.translatable("questsicons.team.replaced." + mode.id(), p.getDisplayName()));
            }
        }
    }

    private static int teamLeave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        QuestServer qs = qs();
        TeamData current = qs.team(p);
        if (current.members.size() <= 1) {
            c.getSource().sendFailure(Component.translatable("questsicons.team.alone"));
            return 0;
        }
        leave(qs, p, current);
        qs.markDirty(qs.team(p));
        c.getSource().sendSuccess(() -> Component.translatable("questsicons.team.left"), false);
        return 1;
    }

    /** Takes the player out of a team (a team nobody is left in is deleted). */
    private static void removeFromTeam(QuestServer qs, ServerPlayer p, TeamData team) {
        UUID u = p.getUUID();
        team.members.remove(u);
        team.memberNames.remove(u);
        if (team.members.isEmpty()) {
            qs.data().teams.remove(team.id);
        } else {
            if (team.owner.equals(u)) team.owner = team.members.iterator().next();
            qs.markDirty(team);
        }
        qs.data().playerTeam.remove(u);
        qs.data().setDirty();
    }

    /** Removes the player from a shared team; they get a personal team with a copy of the progress made together. */
    private static void leave(QuestServer qs, ServerPlayer p, TeamData team) {
        UUID u = p.getUUID();
        TeamData fresh = team.copyFor(u, p.getGameProfile().name());
        removeFromTeam(qs, p, team);
        qs.data().teams.put(fresh.id, fresh);
        qs.data().playerTeam.put(u, fresh.id);
        qs.data().setDirty();
    }
}
