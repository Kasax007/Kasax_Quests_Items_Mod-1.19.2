package net.kasax.questsicons.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.progress.PresentData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.NoteBlock;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Presents for everybody on certain days of the year. The modpack sets them in {@code pack_options.json}; without
 * {@code "presents"} nothing happens. Whoever plays on one of the days, in singleplayer or on a server, gets the present
 * once per world and year, a few seconds after joining or when the day begins. In creative mode it waits for a free slot.
 *
 * <pre>
 * "presents": [{
 *   "id": "birthday",
 *   "from": "06-20", "to": "06-21",             the days (month-day) by the clock of the game or the server
 *   "extra_hours_on_servers": 9,                 a server goes on that much longer, for players in other time zones
 *   "title": …, "subtitle": …, "message": …,     text components, each optional
 *   "wrapping": {"id": "minecraft:chest", …},    an item with a container; without it the contents are given one by one
 *   "contents": [{"id": "minecraft:cookie", "count": 8}, …],
 *   "tune": "10 . 10 . 10 . . .",                bells: notes 0 to 24 as on a note block, "." rings on; 3 ticks each
 *   "snow": true                                 snowflakes around the player
 * }]
 * </pre>
 */
public final class Presents {
    /** Ticks between two looks at the calendar. */
    private static final int LOOK = 40;
    /** Ticks between two hints that a present is waiting; a multiple of {@link #LOOK}. */
    private static final int HINT = 200;
    /** A player's first ticks: the game is still loading, the pack's own greeting comes first. */
    private static final int SETTLE = 120;
    private static final int STEP = 3;
    /** What a chest holds. */
    private static final int MOST = 27;

    private static List<Present> presents = List.of();
    private static final List<Performance> playing = new ArrayList<>();

    /** One entry of the list. The items and texts stay JSON until they are needed: they may name things of other mods. */
    record Present(String id, MonthDay from, MonthDay to, int extraHours, @Nullable JsonElement title, @Nullable JsonElement subtitle,
                   @Nullable JsonElement message, @Nullable JsonObject wrapping, List<JsonObject> contents, int[] tune, boolean snow) {
        /** The key under which it is remembered ("birthday 2026") while its days last, else null. */
        @Nullable String today(LocalDateTime now, boolean server) {
            for (int year = now.getYear() - 1; year <= now.getYear(); year++) {
                LocalDateTime start = from.atYear(year).atStartOfDay();
                LocalDateTime end = to.atYear(to.isBefore(from) ? year + 1 : year).plusDays(1).atStartOfDay().plusHours(server ? extraHours : 0);
                if (!now.isBefore(start) && now.isBefore(end)) return id + " " + year;
            }
            return null;
        }
    }

    /** The bells and the snow for one player. */
    private static final class Performance {
        private final ServerPlayer player;
        private final Present present;
        private int tick;

        private Performance(ServerPlayer player, Present present) {
            this.player = player;
            this.present = present;
        }

        /** @return true when it is over */
        private boolean play() {
            if (player.hasDisconnected() || !player.isAlive()) return true;
            int[] tune = present.tune;
            if (tick % STEP == 0 && tick / STEP < tune.length && tune[tick / STEP] >= 0) {
                player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_BELL, SoundSource.RECORDS,
                        player.getX(), player.getEyeY(), player.getZ(), 0.6F, NoteBlock.getPitchFromNote(tune[tick / STEP]), 0L));
            }
            if (present.snow && tick % 4 == 0) {
                ((ServerLevel) player.level()).sendParticles(player, ParticleTypes.SNOWFLAKE, false, false,
                        player.getX(), player.getY() + 2.6, player.getZ(), 6, 1.6, 0.4, 1.6, 0.01);
            }
            return ++tick > Math.max(tune.length * STEP, present.snow ? 100 : 0);
        }
    }

    private Presents() {
    }

    // ------------------------------------------------------------------------------- the file

    /** Reads the presents from the pack options again (server start). */
    public static void reload() {
        playing.clear();
        presents = load(PackOptions.file());
        if (!presents.isEmpty()) QuestsIcons.LOGGER.info("{} present(s) in the pack options", presents.size());
    }

    static List<Present> load(Path file) {
        if (!Files.isRegularFile(file)) return List.of();
        try {
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            return List.of();   // PackOptions has already said what is wrong with the file
        }
    }

    /** The presents of the pack options; an entry with a mistake is left out, with a line in the log. */
    static List<Present> parse(String json) {
        JsonElement list = JsonParser.parseString(json).getAsJsonObject().get("presents");
        if (list == null) return List.of();
        List<Present> result = new ArrayList<>();
        for (JsonElement e : list.isJsonArray() ? list.getAsJsonArray() : new JsonArray()) {
            try {
                result.add(read(e.getAsJsonObject()));
            } catch (RuntimeException ex) {
                QuestsIcons.LOGGER.warn("Pack option presents: entry left out ({})", ex.toString());
            }
        }
        return List.copyOf(result);
    }

    private static Present read(JsonObject o) {
        String id = o.has("id") ? o.get("id").getAsString() : "";
        if (!id.matches("[a-z0-9_]+")) throw new IllegalArgumentException("id '" + id + "' must be a word of a-z, 0-9 and _");
        MonthDay from = day(o, "from");
        MonthDay to = o.has("to") ? day(o, "to") : from;
        int hours = o.has("extra_hours_on_servers") ? Math.clamp(o.get("extra_hours_on_servers").getAsInt(), 0, 26) : 0;
        List<JsonObject> contents = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("contents")) contents.add(e.getAsJsonObject());
        return new Present(id, from, to, hours, o.get("title"), o.get("subtitle"), o.get("message"),
                o.has("wrapping") ? o.getAsJsonObject("wrapping") : null, List.copyOf(contents),
                tune(o.has("tune") ? o.get("tune").getAsString() : ""), o.has("snow") && o.get("snow").getAsBoolean());
    }

    private static MonthDay day(JsonObject o, String key) {
        try {
            return MonthDay.parse("--" + o.get(key).getAsString());
        } catch (DateTimeException | NullPointerException e) {
            throw new IllegalArgumentException("'" + key + "' must be a day such as 06-20");
        }
    }

    /** One number per step: the note, or -1 while the last one rings on. */
    static int[] tune(String text) {
        if (text.isBlank()) return new int[0];
        String[] steps = text.trim().split("\\s+");
        int[] notes = new int[steps.length];
        for (int i = 0; i < steps.length; i++) {
            notes[i] = steps[i].equals(".") ? -1 : Integer.parseInt(steps[i]);
            if (notes[i] < -1 || notes[i] > 24) throw new IllegalArgumentException("tune: note " + steps[i] + " is not between 0 and 24");
        }
        return notes;
    }

    // ------------------------------------------------------------------------------- the giving

    /** Every server tick. */
    public static void tick(MinecraftServer server) {
        if (presents.isEmpty()) return;
        playing.removeIf(Performance::play);
        if (server.getTickCount() % LOOK != 0) return;
        LocalDateTime now = null;
        for (Present present : presents) {
            if (now == null) now = LocalDateTime.now();
            String key = present.today(now, server.isDedicatedServer());
            if (key == null) continue;
            PresentData data = PresentData.get(server);
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
                if (player.tickCount < SETTLE || !player.connection.hasClientLoaded() || !player.isAlive() || player.isSpectator()) continue;
                if (data.has(key, player.getUUID())) continue;
                if (!hasRoom(player)) {
                    if (server.getTickCount() % HINT == 0) player.sendOverlayMessage(Component.translatable("questsicons.present.make_room"));
                    continue;
                }
                if (data.add(key, player.getUUID())) give(player, present);   // noted first: a mistake in it must not repeat
            }
        }
    }

    public static List<String> ids() {
        return presents.stream().map(Present::id).toList();
    }

    /** In creative mode a full inventory destroys whatever it touches, even an item that lies at the player's feet. */
    private static boolean hasRoom(ServerPlayer player) {
        return !player.hasInfiniteMaterials() || player.getInventory().getFreeSlot() >= 0;
    }

    /**
     * Gives the present now, whatever day it is and whether or not the player has had it (command).
     *
     * @return false if there is no such present or no room for it (creative mode only)
     */
    public static boolean give(ServerPlayer player, String id) {
        if (!hasRoom(player)) return false;
        for (Present present : presents) {
            if (present.id.equals(id)) {
                give(player, present);
                return true;
            }
        }
        return false;
    }

    private static void give(ServerPlayer player, Present present) {
        RegistryOps<JsonElement> ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (ItemStack stack : pack(present, ops)) hand(player, stack);
        Component title = text(present.title, ops), subtitle = text(present.subtitle, ops), message = text(present.message, ops);
        if (title != null || subtitle != null) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
            if (subtitle != null) player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title == null ? Component.empty() : title));
        }
        if (message != null) player.sendSystemMessage(message);
        playing.add(new Performance(player, present));
        QuestsIcons.LOGGER.info("Gave the present '{}' to {}", present.id, player.getGameProfile().name());
    }

    /** The contents in their wrapping, slot by slot. An item of a missing mod leaves its slot empty. */
    private static List<ItemStack> pack(Present present, RegistryOps<JsonElement> ops) {
        List<ItemStack> contents = new ArrayList<>();
        for (JsonObject o : present.contents) contents.add(item(o, ops));
        ItemStack wrapping = present.wrapping == null ? ItemStack.EMPTY : item(present.wrapping, ops);
        if (wrapping.isEmpty() || contents.stream().allMatch(ItemStack::isEmpty)) return contents;
        List<ItemStack> given = new ArrayList<>();
        wrapping.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.subList(0, Math.min(MOST, contents.size()))));
        given.add(wrapping);
        if (contents.size() > MOST) given.addAll(contents.subList(MOST, contents.size()));
        return given;
    }

    private static ItemStack item(JsonObject o, RegistryOps<JsonElement> ops) {
        return ItemStack.CODEC.parse(ops, o).resultOrPartial(e -> QuestsIcons.LOGGER.warn("Present: item left out ({})", e)).orElse(ItemStack.EMPTY).copy();
    }

    private static @Nullable Component text(@Nullable JsonElement json, RegistryOps<JsonElement> ops) {
        return json == null ? null : ComponentSerialization.CODEC.parse(ops, json)
                .resultOrPartial(e -> QuestsIcons.LOGGER.warn("Present: text left out ({})", e)).orElse(null);
    }

    /** Into the inventory; if that is full, to the player's feet, where only they can pick it up and it does not vanish. */
    private static void hand(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || player.getInventory().add(stack) || stack.isEmpty()) return;
        UUID owner = player.getUUID();
        ItemEntity item = player.drop(stack, false, Prediction.SERVER_ONLY);
        if (item == null) return;
        item.setNoPickUpDelay();
        item.setTarget(owner);
        item.setUnlimitedLifetime();
    }
}
