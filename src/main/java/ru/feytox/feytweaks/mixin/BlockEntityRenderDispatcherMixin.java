package ru.feytox.feytweaks.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.feytox.feytweaks.client.FTConfig;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private void cull(BlockEntity entity, float tick, ModelFeatureRenderer.CrumblingOverlay overlay,
                      boolean global, CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (!FTConfig.toggleMod) return;
        AABB box;
        if (entity instanceof SignBlockEntity && FTConfig.signCulling) {
            box = new AABB(entity.getBlockPos()).inflate(1);
        } else if (entity instanceof BeaconBlockEntity && FTConfig.beaconCulling) {
            var pos = entity.getBlockPos();
            // Match the scaled beam radius and include all sections below the final 2048-block beam.
            var camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
            double radius = Math.max(1, camera.subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos)).horizontalDistance() / 96 * .25);
            int height = 2048;
            var sections = ((BeaconBlockEntity) entity).getBeamSections();
            for (int i = 0; i + 1 < sections.size(); i++) height += sections.get(i).getHeight();
            box = new AABB(pos.getX() - radius, pos.getY() - 1, pos.getZ() - radius,
                    pos.getX() + 1 + radius, pos.getY() + height, pos.getZ() + 1 + radius);
        } else return;
        if (!Minecraft.getInstance().gameRenderer.mainCamera().getCullFrustum().isVisible(box)) cir.setReturnValue(null);
    }
}
