package dev.dmenu.mixin;

import dev.dmenu.DungeonsMenu;
import dev.dmenu.GlassButton;
import dev.dmenu.Sounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClickableWidget.class)
public abstract class HoverSoundMixin {
    @Shadow protected boolean hovered;
    @Shadow public boolean active;
    @Unique private boolean dmenu$wasHovered;

    @Inject(method = "render", at = @At("TAIL"))
    private void dmenu$hover(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Object self = this;
        if (hovered && !dmenu$wasHovered && active && DungeonsMenu.enabled
                && (self instanceof PressableWidget || self instanceof SliderWidget || self instanceof GlassButton)) {
            Sounds.hover();
        }
        dmenu$wasHovered = hovered;
    }
}
