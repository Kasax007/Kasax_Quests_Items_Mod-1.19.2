package net.kasax.questsicons.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.kasax.questsicons.QuestsIcons;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Recipes for things of other mods that have none of their own. They change the balance of a pack, so each of them is
 * off until the pack switches it on in {@code config/questsicons/pack_options.json}:
 *
 * <pre>
 * "pack_recipes": {
 *   "infinite_drawer_upgrade": true
 * }
 * </pre>
 *
 * The recipe files ask for their switch with the load condition {@code questsicons:pack_recipe}. The file is read each
 * time the data packs are loaded, so after a change {@code /reload} is enough.
 */
public final class PackRecipes {
    static final String KEY = "pack_recipes";
    /** Storage Drawers: the upgrade with which a drawer never gets full. */
    public static final String INFINITE_DRAWER_UPGRADE = "infinite_drawer_upgrade";
    static final Set<String> KNOWN = Set.of(INFINITE_DRAWER_UPGRADE);

    private PackRecipes() {
    }

    public static void init() {
        ResourceConditions.register(Condition.TYPE);
    }

    /** The recipes the text switches on. Unknown names and values that are not true/false are logged and ignored. */
    static Set<String> parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Set<String> on = new TreeSet<>();
        JsonElement recipes = o.get(KEY);
        if (recipes == null) return on;
        if (!recipes.isJsonObject()) {
            QuestsIcons.LOGGER.warn("Pack option {} must be an object like {\"{}\": true}, no pack recipe is switched on", KEY, INFINITE_DRAWER_UPGRADE);
            return on;
        }
        for (Map.Entry<String, JsonElement> e : recipes.getAsJsonObject().entrySet()) {
            if (e.getKey().startsWith("_")) continue; // comments
            JsonElement v = e.getValue();
            if (!KNOWN.contains(e.getKey())) {
                QuestsIcons.LOGGER.warn("Pack option {}: unknown recipe '{}' (known: {})", KEY, e.getKey(), String.join(", ", new TreeSet<>(KNOWN)));
            } else if (!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isBoolean()) {
                QuestsIcons.LOGGER.warn("Pack option {}: '{}' must be true or false, leaving it off", KEY, e.getKey());
            } else if (v.getAsBoolean()) {
                on.add(e.getKey());
            }
        }
        return on;
    }

    /** The recipes switched on in the file; none if it is missing or broken (with a line in the log). */
    static Set<String> load(Path file) {
        if (!Files.isRegularFile(file)) return Set.of();
        try {
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            QuestsIcons.LOGGER.warn("Could not read the pack recipes in {} ({}), all of them stay off", file, e.toString());
            return Set.of();
        }
    }

    /** {@code {"condition": "questsicons:pack_recipe", "recipe": "infinite_drawer_upgrade"}} */
    record Condition(String recipe) implements ResourceCondition {
        static final MapCodec<Condition> CODEC = Codec.STRING.fieldOf("recipe").xmap(Condition::new, Condition::recipe);
        static final ResourceConditionType<Condition> TYPE = ResourceConditionType.create(Identifier.fromNamespaceAndPath(QuestsIcons.MOD_ID, "pack_recipe"), CODEC);

        @Override
        public ResourceConditionType<?> getType() {
            return TYPE;
        }

        @Override
        public boolean test(RegistryOps.RegistryInfoLookup registries) {
            return load(PackOptions.file()).contains(this.recipe);
        }
    }
}
