package net.kasax.questsicons.packfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Pack fix {@code nameless_trinkets_server} (only with Nameless Trinkets, only on a dedicated server): the server can load one more
 * class of the mod.
 * <p>
 * The class also holds a method for the item's tooltip, which uses the client's level. Java looks at all methods of a class before
 * it runs the first one, and a dedicated server has no such level. Only the client makes tooltips, so the server's copy of the
 * method is left empty here. What the trinket does is unchanged.
 */
@Pseudo
@Mixin(targets = "com.cozary.nameless_trinkets.events.LunarCrestHandler", remap = false)
public abstract class NamelessLunarCrestMixin {
    /**
     * @author Kasax
     * @reason only the client can run the original, and with it in the class a dedicated server cannot use the rest either
     */
    @Overwrite(remap = false)
    public static double getCurrentClientBonus() {
        return 0;
    }
}
