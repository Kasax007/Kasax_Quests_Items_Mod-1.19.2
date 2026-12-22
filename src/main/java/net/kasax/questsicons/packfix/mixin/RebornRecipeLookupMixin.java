package net.kasax.questsicons.packfix.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/**
 * Pack fix {@code techreborn_recipe_lookup}: Tech Reborn picks the recipes of one machine out of all recipes of the
 * game, and a running machine asks in every tick. Minecraft keeps the recipes sorted by type already: the same recipes
 * in the same order, without the walk through all the others.
 */
@Pseudo
@Mixin(targets = "reborncore.common.crafting.RecipeUtils", remap = false)
public abstract class RebornRecipeLookupMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "streamRecipeEntries", at = @At("HEAD"), cancellable = true, remap = false)
    private static void questsicons$byType(Level level, RecipeType<?> type, CallbackInfoReturnable<Stream<RecipeHolder<Recipe<?>>>> cir) {
        if (level instanceof ServerLevel server) cir.setReturnValue((Stream) server.recipeAccess().getAllOfType((RecipeType) type).stream());
    }
}
