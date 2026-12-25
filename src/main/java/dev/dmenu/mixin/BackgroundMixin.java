package dev.dmenu.mixin;

import dev.dmenu.DungeonsMenu;
import dev.dmenu.Slideshow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dünya dışındaki bütün menülerde (ayarlar, silme onayı, dünya listesi...) seçilen arka plan kalır. */
@Mixin(Screen.class)
public abstract class BackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void dmenu$background(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!DungeonsMenu.enabled || MinecraftClient.getInstance().world != null) return;
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        Slideshow.draw(context, width, height);
        context.fill(0, 0, width, height, 0x66000000);
        ci.cancel();
    }
}
