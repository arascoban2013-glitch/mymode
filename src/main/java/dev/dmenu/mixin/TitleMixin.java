package dev.dmenu.mixin;

import dev.dmenu.DungeonsMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Özel menüye geçmeden önce vanilla ana menü bir an bile görünmesin. */
@Mixin(TitleScreen.class)
public abstract class TitleMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void dmenu$hide(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!DungeonsMenu.enabled) return;
        context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(), 0xFF000000);
        ci.cancel();
    }
}
