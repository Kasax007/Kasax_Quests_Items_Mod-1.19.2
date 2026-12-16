package net.kasax.questsicons.client;

import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.server.PackOptions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Runs the pack's key migrations ({@link KeyMigrations}) once the game has read options.txt. */
@Environment(EnvType.CLIENT)
public final class KeyMigrationRunner {
    private KeyMigrationRunner() {
    }

    public static void run(Minecraft mc) {
        Path file = PackOptions.file();
        if (!Files.isRegularFile(file)) return;
        List<KeyMigrations.Migration> all;
        try {
            all = KeyMigrations.parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            QuestsIcons.LOGGER.warn("Could not read the key migrations in {} ({})", file, e.toString());
            return;
        }
        if (all.isEmpty()) return;
        Path journal = KeyMigrations.journal(FabricLoader.getInstance().getConfigDir());
        Set<String> done = KeyMigrations.readJournal(journal);
        List<String> ran = new ArrayList<>();
        int moved = 0;
        for (KeyMigrations.Migration m : all) {
            if (done.contains(m.id())) continue;
            Map<String, KeyMapping> byName = new HashMap<>();
            Map<String, String> keys = new LinkedHashMap<>();
            Set<String> shared = new HashSet<>();
            for (KeyMapping k : mc.options.keyMappings) {
                byName.put(k.getName(), k);
                keys.put(k.getName(), k.saveString());
                if (k.getCategory() == KeyMapping.Category.DEBUG) shared.add(k.getName());
            }
            Map<String, String> bad = new LinkedHashMap<>();
            List<KeyMigrations.Move> valid = new ArrayList<>();
            for (KeyMigrations.Move mv : m.moves()) {
                if (!isKey(mv.from()) || !isKey(mv.to())) bad.put(mv.binding(), "unknown key name " + (isKey(mv.from()) ? mv.to() : mv.from()));
                else valid.add(mv);
            }
            KeyMigrations.Plan plan = KeyMigrations.plan(new KeyMigrations.Migration(m.id(), valid), keys, shared);
            for (KeyMigrations.Move mv : plan.moves()) byName.get(mv.binding()).setKey(InputConstants.getKey(mv.to()));
            moved += plan.moves().size();
            Map<String, String> kept = new LinkedHashMap<>(bad);
            kept.putAll(plan.kept());
            List<String> movedText = plan.moves().stream().map(mv -> mv.binding() + " " + mv.from() + " -> " + mv.to()).toList();
            List<String> keptText = kept.entrySet().stream().map(e -> e.getKey() + " (" + e.getValue() + ")").toList();
            QuestsIcons.LOGGER.info("Key migration '{}': moved {} of {} key bindings{}{}", m.id(), plan.moves().size(), m.moves().size(),
                    movedText.isEmpty() ? "" : ": " + String.join(", ", movedText),
                    keptText.isEmpty() ? "" : "; kept " + String.join(", ", keptText));
            ran.add(m.id());
        }
        if (moved > 0) {
            KeyMapping.resetMapping();
            mc.options.save();
        }
        if (!ran.isEmpty()) {
            try {
                KeyMigrations.writeJournal(journal, ran);
            } catch (IOException e) {
                QuestsIcons.LOGGER.warn("Could not write {} ({}); the key migrations run again at the next start", journal, e.toString());
            }
        }
    }

    /** A key name Minecraft knows, spelled the way options.txt spells it. */
    static boolean isKey(String name) {
        if (KeyMigrations.UNBOUND.equals(name)) return true;
        try {
            InputConstants.Key key = InputConstants.getKey(name);
            return key != InputConstants.UNKNOWN && key.getName().equals(name);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
