package ru.feytox.feytweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.feytox.feytweaks.client.FTConfig;

@Mixin(AbstractSignRenderer.class)
public class SignBlockEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/SignBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("TAIL"))
    private void updateText(SignBlockEntity sign, SignRenderState state, float tick, Vec3 camera,
                            ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo ci) {
        if (!FTConfig.toggleMod) return;
        double distance = camera.distanceToSqr(Vec3.atLowerCornerOf(sign.getBlockPos()));
        if (FTConfig.hideTexts && distance > FTConfig.textDistance * FTConfig.textDistance) {
            state.frontText = null;
            state.backText = null;
        } else if (FTConfig.hideGlow && distance >= FTConfig.hideGlowDistance * FTConfig.hideGlowDistance) {
            if (state.frontText != null) state.frontText = state.frontText.withGlowingText(false);
            if (state.backText != null) state.backText = state.backText.withGlowingText(false);
        }
    }

    @WrapOperation(method = "submitSignText", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitText(Lcom/mojang/blaze3d/vertex/PoseStack;FFLnet/minecraft/util/FormattedCharSequence;ZLnet/minecraft/client/gui/Font$DisplayMode;IIII)V"))
    private void simplifyGlow(SubmitNodeCollector collector, PoseStack pose, float x, float y, FormattedCharSequence text,
                              boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline,
                              Operation<Void> original) {
        if (FTConfig.toggleMod && outline != 0 && (FTConfig.simpleGlow || FTConfig.fastGlowToShadow)) {
            if (color == 0xff000000) color = outline;
            outline = 0;
            shadow = FTConfig.fastGlowToShadow;
        }
        original.call(collector, pose, x, y, text, shadow, mode, light, color, background, outline);
    }
}
