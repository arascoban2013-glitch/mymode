package dev.dmenu.mixin;

import dev.dmenu.Cinematic;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void dmenu$cinematic(CallbackInfo ci) {
        Cinematic.Shot shot = Cinematic.shot();
        if (shot == null) return;
        thirdPerson = shot.body();
        setRotation(shot.yaw(), shot.pitch());
        setPos(shot.x(), shot.y(), shot.z());
    }
}
