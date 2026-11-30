package dev.alexandrs.acustom4vics.mixin;

import dev.alexandrs.acustom4vics.smoke.GunSmoke;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Point Blank creates one GunClientState per gun/player. We hang a tiny shot listener on each of them
 * (public API: GunClientState#addListener + GunStateListener#onStartFiring). No PB internals are modified.
 */
@Mixin(targets = "com.vicmatskiv.pointblank.client.GunClientState", remap = false)
public abstract class GunClientStateMixin {
    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void acustom4vics$attachSmoke(CallbackInfo ci) {
        GunSmoke.attach(this);
    }
}
