package dev.alexandrs.acustom4vics.smoke;

import com.vicmatskiv.pointblank.client.GunClientState;
import com.vicmatskiv.pointblank.client.GunStateListener;
import com.vicmatskiv.pointblank.client.GunStatePoseProvider;
import com.vicmatskiv.pointblank.client.GunStatePoseProvider.PoseContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Everything that touches Point Blank classes lives here, so the rest of the mod loads fine without it.
 * Only ever used after FabricLoader.isModLoaded("pointblank").
 */
public final class PbBridge {
    private PbBridge() {}

    /** Called from GunClientStateMixin for every new per-gun state object. */
    public static void attach(Object state) {
        ((GunClientState) state).addListener(new ShotListener());
    }

    public static java.util.UUID idOf(Object state) { return ((GunClientState) state).getId(); }

    public static Object mainHeldState(PlayerEntity player) { return GunClientState.getMainHeldState(player); }

    /** {position, direction} in world space as last captured by Point Blank's renderer, or null. */
    public static Vec3d[] positionAndDirection(Object state, boolean firstPerson, boolean attachmentMuzzle) {
        PoseContext ctx = attachmentMuzzle
            ? (firstPerson ? PoseContext.FIRST_PERSON_MUZZLE : PoseContext.THIRD_PERSON_MUZZLE)
            : (firstPerson ? PoseContext.FIRST_PERSON_MUZZLE_FLASH : PoseContext.THIRD_PERSON_MUZZLE_FLASH);
        return GunStatePoseProvider.getInstance().getPositionAndDirection((GunClientState) state, ctx);
    }

    /** Pose matrix at the muzzleflash bone pivot (model blocks -> rotated, scaled space). Copy, or null. */
    public static Matrix4f muzzlePose(Object state, boolean firstPerson) {
        PoseContext ctx = firstPerson ? PoseContext.FIRST_PERSON_MUZZLE_FLASH : PoseContext.THIRD_PERSON_MUZZLE_FLASH;
        MatrixStack.Entry pose = GunStatePoseProvider.getInstance().getPose((GunClientState) state, ctx);
        return pose == null ? null : new Matrix4f(pose.getPositionMatrix());
    }

    /** Point Blank fires onStartFiring once per shot, for the local player and for other players. */
    private static final class ShotListener implements GunStateListener {
        @Override
        public void onRenderTick(LivingEntity entity, GunClientState state, ItemStack stack,
                                 ModelTransformationMode mode, float partialTick) {
            // not used
        }

        @Override
        public void onStartFiring(LivingEntity entity, GunClientState state, ItemStack stack) {
            GunSmoke.onShot(entity, state, state.getId(), stack);
        }
    }
}
