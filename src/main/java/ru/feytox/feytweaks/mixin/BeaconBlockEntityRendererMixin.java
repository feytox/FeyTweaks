package ru.feytox.feytweaks.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.feytox.feytweaks.client.FTConfig;
import java.util.List;

@Mixin(BeaconRenderer.class)
public class BeaconBlockEntityRendererMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private static void updateBeam(BlockEntity beacon, BeaconRenderState state, float tick, Vec3 camera, CallbackInfo ci) {
        if (!FTConfig.toggleMod) return;
        if (FTConfig.optimizeBeam) state.animationTime = 0;
        Vec3 delta = camera.subtract(Vec3.atCenterOf(beacon.getBlockPos()));
        if (FTConfig.hideBeam && delta.horizontalDistanceSqr() > FTConfig.beamDistance * FTConfig.beamDistance) {
            state.sections = List.of();
        }
    }

    @WrapWithCondition(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V", ordinal = 1))
    private static boolean skipOuterLayer(SubmitNodeCollector collector, PoseStack pose, RenderType type,
                                           SubmitNodeCollector.CustomGeometryRenderer renderer) {
        return !FTConfig.toggleMod || !FTConfig.optimizeBeam;
    }
}
