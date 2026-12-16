package ru.feytox.feytweaks.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import ru.feytox.feytweaks.client.FTConfig;

@Mixin(Font.class)
public class TextRendererMixin {
    @ModifyConstant(method = "prepare8xTextOutline", constant = @Constant(intValue = -1), require = 2)
    private int shadowOutline(int original) {
        return FTConfig.toggleMod && FTConfig.glowToShadow ? 1 : original;
    }
}
