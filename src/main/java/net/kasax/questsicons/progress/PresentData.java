package net.kasax.questsicons.progress;

import com.mojang.serialization.Codec;
import net.kasax.questsicons.QuestsIcons;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Who has had which present, stored with the world ({@code data/questsicons/presents.dat}); see {@link net.kasax.questsicons.server.Presents}. */
public final class PresentData extends SavedData {
    private static final Codec<PresentData> CODEC = Codec.unboundedMap(Codec.STRING, UUIDUtil.CODEC_SET)
            .xmap(PresentData::new, d -> d.given);

    public static final SavedDataType<PresentData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(QuestsIcons.MOD_ID, "presents"), PresentData::new, CODEC, DataFixTypes.LEVEL);

    /** Present and year ("birthday 2026") to the players who have had it. */
    private final Map<String, Set<UUID>> given = new TreeMap<>();

    public PresentData() {
    }

    private PresentData(Map<String, Set<UUID>> saved) {
        saved.forEach((key, players) -> given.put(key, new HashSet<>(players)));
    }

    public static PresentData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean has(String key, UUID player) {
        return given.getOrDefault(key, Set.of()).contains(player);
    }

    /** @return false if the player has had it before */
    public boolean add(String key, UUID player) {
        boolean fresh = given.computeIfAbsent(key, k -> new HashSet<>()).add(player);
        if (fresh) setDirty();
        return fresh;
    }
}
