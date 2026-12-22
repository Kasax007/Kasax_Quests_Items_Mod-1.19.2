package net.kasax.questsicons.packfix;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Applies a mixin of questsicons.packfixes.mixins.json only when the pack switched its fix on in
 * {@code config/questsicons/pack_options.json} and the mods it fixes are installed. Without the file nothing is applied.
 */
public class PackFixesPlugin implements IMixinConfigPlugin {
    private Set<PackFix> active = EnumSet.noneOf(PackFix.class);

    @Override
    public void onLoad(String mixinPackage) {
        FabricLoader loader = FabricLoader.getInstance();
        Path file = loader.getConfigDir().resolve("questsicons").resolve("pack_options.json");
        active = PackFixes.active(PackFixes.load(file), loader::isModLoaded, file);
        PackFixes.setInForce(active);
        if (active.contains(PackFix.MISSING_NAMES)) MissingNames.load(file);
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        PackFix fix = PackFix.byMixin(mixinClassName);
        return fix != null && active.contains(fix);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        PackFix fix = PackFix.byMixin(mixinClassName);
        PackFixes.LOGGER.info("Pack fix {} is active ({})", fix == null ? mixinClassName : fix.id(), targetClassName);
    }
}
