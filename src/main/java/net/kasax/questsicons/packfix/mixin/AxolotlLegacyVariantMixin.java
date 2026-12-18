package net.kasax.questsicons.packfix.mixin;

import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack fix {@code axolotl_legacy_variant} (only with More Axolotl Variants API, see PackFix): keeps the colour of
 * axolotls that were saved before More Axolotl Variants came into the pack.
 * <p>
 * Vanilla 26.3 saves an axolotl's colour as a number ({@code "Variant": 0..4}). More Axolotl Variants API 2.4.0 reads
 * the old field only as text and replaces vanilla's own read, so such an axolotl loads as lucy (pink) and keeps that
 * colour once its chunk is saved again. When the new {@code "variant"} field is missing and the old one is a number,
 * this sets the vanilla variant again after loading; the API turns it into its own variant. Runs after the API's own
 * injection (priority 1500 &gt; 1000).
 */
@Mixin(value = Axolotl.class, priority = 1500)
public abstract class AxolotlLegacyVariantMixin {
    @Shadow
    private void setVariant(Axolotl.Variant variant) {
        throw new AssertionError();
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void questsicons$keepLegacyVariant(ValueInput input, CallbackInfo ci) {
        if (input.getString("variant").isPresent()) {
            return;
        }
        input.getInt("Variant").ifPresent(id -> this.setVariant(Axolotl.Variant.byId(id)));
    }
}
