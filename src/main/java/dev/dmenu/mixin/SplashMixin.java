package dev.dmenu.mixin;

import dev.dmenu.Splash;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public class SplashMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void dmenu$splash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Splash.draw(context);
    }
}
