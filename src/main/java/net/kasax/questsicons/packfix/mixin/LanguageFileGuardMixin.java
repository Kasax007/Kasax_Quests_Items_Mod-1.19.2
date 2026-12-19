package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.PackFixLog;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.InputStream;
import java.util.function.BiConsumer;

/**
 * Pack fix {@code lang_skip_broken_files} (client, see PackFix): one broken language file of one mod no longer takes the
 * whole language with it.
 * <p>
 * {@code ClientLanguage.appendFrom} reads every pack's {@code lang/<code>.json} and only catches IOException. Gson
 * reports a syntax error (a missing comma, Chalk 3.2.0's ko_kr.json) as JsonSyntaxException, a value that is not a text
 * as JsonSyntaxException and an empty file as NullPointerException: these end the reload of the language, and the game
 * shows raw keys (player report 19.12.2026: Korean showed only keys such as gui.done). The broken file is skipped with a
 * line in the log; the others load, the mod's texts fall back to English.
 */
@Mixin(ClientLanguage.class)
public abstract class LanguageFileGuardMixin {
    @WrapOperation(method = "appendFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;loadFromJson(Ljava/io/InputStream;Ljava/util/function/BiConsumer;)V"))
    private static void questsicons$skipBrokenFile(InputStream stream, BiConsumer<String, String> output, Operation<Void> original,
                                                   @Local(argsOnly = true) String languageCode, @Local Resource resource) {
        try {
            original.call(stream, output);
        } catch (RuntimeException e) {
            PackFixLog.brokenLanguageFile(languageCode, resource.sourcePackId(), e);
        }
    }
}
