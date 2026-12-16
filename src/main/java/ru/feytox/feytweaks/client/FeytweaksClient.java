package ru.feytox.feytweaks.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class FeytweaksClient implements ClientModInitializer {
    public static final String MOD_ID = "feytweaks";

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key." + MOD_ID + ".openConfigKey",
                InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(),
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "config"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) client.gui.setScreen(FTConfig.getScreen(client.gui.screen(), MOD_ID));
        });
    }
}
