package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.MissingNames;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

/**
 * Pack fix {@code missing_names} (client, see PackFix and MissingNames): {@code ClientLanguage.loadFrom} collects the
 * texts of all resource packs in a map, English first and the player's language over it, and copies it at the end. The
 * pack's names go in right before that, only where a text is missing.
 */
@Mixin(ClientLanguage.class)
public abstract class MissingNamesMixin {
    @ModifyArg(method = "loadFrom", at = @At(value = "INVOKE", target = "Ljava/util/Map;copyOf(Ljava/util/Map;)Ljava/util/Map;"))
    private static Map<String, String> questsicons$fillMissingNames(Map<String, String> texts) {
        MissingNames.fill(texts);
        return texts;
    }
}
