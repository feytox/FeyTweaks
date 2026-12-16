package ru.feytox.feytweaks.test;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.StandingSignRenderer;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.StandingSignRenderState;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.Vec3;
import ru.feytox.feytweaks.client.FTConfig;

public class FeyTweaksClientTest implements FabricClientGameTest {
    private static final BlockPos SIGN = new BlockPos(0, 101, 0);
    private static final BlockPos BEACON = new BlockPos(3, 101, 0);
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static final class Submits {
        final List<Object[]> text = new ArrayList<>();
        int geometry;
        final SubmitNodeCollector collector = (SubmitNodeCollector) Proxy.newProxyInstance(
            SubmitNodeCollector.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, (proxy, method, args) -> {
                if (method.getName().equals("submitText")) text.add(args);
                if (method.getName().equals("submitCustomGeometry")) geometry++;
                return null;
            });
    }
    private static StandingSignRenderState signState(Minecraft mc, Vec3 camera) {
        SignBlockEntity sign = (SignBlockEntity) mc.level.getBlockEntity(SIGN);
        StandingSignRenderer renderer = (StandingSignRenderer) (Object) mc.getBlockEntityRenderDispatcher().getRenderer(sign);
        var state = renderer.createRenderState();
        renderer.extractRenderState(sign, state, 0, camera, null);
        return state;
    }
    private static Submits signSubmits(Minecraft mc) {
        var sign = (SignBlockEntity) mc.level.getBlockEntity(SIGN);
        StandingSignRenderer renderer = (StandingSignRenderer) (Object) mc.getBlockEntityRenderDispatcher().getRenderer(sign);
        Submits submits = new Submits();
        renderer.submit(signState(mc, Vec3.atCenterOf(SIGN)), new PoseStack(), submits.collector, new CameraRenderState());
        return submits;
    }
    private static int outlineGlyphs(Minecraft mc) {
        int[] count = {0};
        mc.font.prepare8xTextOutline(FormattedCharSequence.forward("Fey", net.minecraft.network.chat.Style.EMPTY), 0, 0, -1)
            .visit(new net.minecraft.client.gui.Font.GlyphVisitor() {
                @Override public void acceptRenderable(net.minecraft.client.gui.font.TextRenderable renderable) { count[0]++; }
            });
        return count[0];
    }
    private static void reset() {
        FTConfig.toggleMod = true;
        FTConfig.hideTexts = true;
        FTConfig.textDistance = 5;
        FTConfig.hideGlow = false;
        FTConfig.hideGlowDistance = 5;
        FTConfig.simpleGlow = true;
        FTConfig.fastGlowToShadow = false;
        FTConfig.glowToShadow = false;
        FTConfig.signCulling = true;
        FTConfig.beaconCulling = true;
        FTConfig.hideBeam = false;
        FTConfig.beamDistance = 15;
        FTConfig.optimizeBeam = true;
    }
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var sp = context.worldBuilder().create()) {
            sp.getServer().runCommand("fill -5 100 -5 7 100 25 minecraft:stone");
            sp.getServer().runCommand("fill -5 101 -5 7 110 25 minecraft:air");
            sp.getServer().runCommand("setblock 0 101 0 minecraft:oak_sign[rotation=0]");
            sp.getServer().runCommand("fill 2 100 -1 4 100 1 minecraft:iron_block");
            sp.getServer().runCommand("setblock 3 101 0 minecraft:beacon");
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("tp @p 0.5 101 3.8 180 8");
            sp.getServer().runOnServer(server -> {
                var level = server.overworld();
                var sign = (SignBlockEntity) level.getBlockEntity(SIGN);
                var text = SignText.EMPTY.asMutable().setLine(0, Component.literal("FeyTweaks"))
                    .setLine(1, Component.literal("Glow test" )).setColor(DyeColor.LIME).setTextGlowing(true).asImmutable();
                sign.setText(text, SignTextSlot.FRONT);
                sign.setText(text, SignTextSlot.BACK);
                level.sendBlockUpdated(SIGN, sign.getBlockState(), sign.getBlockState(), 3);
            });
            sp.getConnection().waitForChunksRender();
            context.waitFor(mc -> mc.level.getBlockEntity(BEACON) instanceof BeaconBlockEntity b && !b.getBeamSections().isEmpty());
            context.runOnClient(mc -> {
                reset();
                var near = signState(mc, new Vec3(0, 101, 3));
                check(near.frontText != null && near.backText != null, "Near sign text must survive");
                var far = signState(mc, new Vec3(0, 101, 10));
                check(far.frontText == null && far.backText == null, "Far sign text must be omitted");
                FTConfig.toggleMod = false;
                check(signState(mc, new Vec3(0, 101, 10)).frontText != null, "Disabled mod must preserve far text");
                FTConfig.toggleMod = true;
                FTConfig.hideTexts = false;
                FTConfig.hideGlow = true;
                check(!signState(mc, new Vec3(0, 101, 10)).frontText.hasGlowingText(), "Far glow must be hidden");
                check(signState(mc, new Vec3(0, 101, 3)).frontText.hasGlowingText(), "Near glow must survive");
                check(((SignBlockEntity) mc.level.getBlockEntity(SIGN)).getText(SignTextSlot.FRONT).hasGlowingText(), "Render changes must not mutate world text");
                reset();
                var simple = signSubmits(mc);
                check(simple.text.size() == 8 && simple.text.stream().allMatch(a -> (int)a[9] == 0), "Simple glow must submit no outline");
                FTConfig.simpleGlow = false;
                var vanilla = signSubmits(mc);
                check(vanilla.text.stream().anyMatch(a -> (int)a[9] != 0), "Vanilla glow must submit an outline");
                FTConfig.fastGlowToShadow = true;
                check(signSubmits(mc).text.stream().allMatch(a -> (boolean)a[4] && (int)a[9] == 0), "Fast shadow must replace outline");
                FTConfig.fastGlowToShadow = false;
                int full = outlineGlyphs(mc);
                FTConfig.glowToShadow = true;
                check(outlineGlyphs(mc) * 8 == full, "Shadow outline must use one copy instead of eight");
                reset();
                var beacon = (BeaconBlockEntity) mc.level.getBlockEntity(BEACON);
                var renderer = new BeaconRenderer<BeaconBlockEntity>();
                var state = renderer.createRenderState();
                renderer.extractRenderState(beacon, state, .5f, Vec3.atCenterOf(BEACON), null);
                check(state.animationTime == 0, "Optimized beam must stop animation");
                var optimized = new Submits();
                renderer.submit(state, new PoseStack(), optimized.collector, new CameraRenderState());
                check(optimized.geometry == state.sections.size(), "Optimized beam must submit one layer per section");
                FTConfig.toggleMod = false;
                renderer.extractRenderState(beacon, state, .5f, Vec3.atCenterOf(BEACON), null);
                check(state.animationTime != 0, "Disabled mod must animate beam");
                var normal = new Submits();
                renderer.submit(state, new PoseStack(), normal.collector, new CameraRenderState());
                check(normal.geometry == 2 * state.sections.size(), "Vanilla beam must submit two layers");
                reset();
                FTConfig.hideBeam = true;
                renderer.extractRenderState(beacon, state, 0, Vec3.atCenterOf(BEACON).add(0, 100, 0), null);
                check(!state.sections.isEmpty(), "Beam distance must ignore height");
                renderer.extractRenderState(beacon, state, 0, Vec3.atCenterOf(BEACON).add(0, 0, 20), null);
                check(state.sections.isEmpty(), "Far beam must be hidden");
                reset();
            });
            context.waitTicks(10);
            context.takeScreenshot("near-simple-glow-optimized-beam");
            context.runOnClient(mc -> FTConfig.toggleMod = false);
            context.waitTicks(5);
            context.takeScreenshot("near-vanilla-glow-beam");
            context.runOnClient(mc -> { reset(); FTConfig.hideBeam = true; });
            sp.getServer().runCommand("tp @p 0.5 101 20 180 3");
            context.waitTicks(20);
            context.takeScreenshot("far-text-and-beam-hidden");
            context.runOnClient(mc -> {
                reset();
                var dispatcher = mc.getBlockEntityRenderDispatcher();
                var camera = mc.gameRenderer.mainCamera();
                Vec3 behind = camera.position().add(0, 0, 30);
                var sign = new SignBlockEntity(BlockPos.containing(behind), mc.level.getBlockState(SIGN));
                sign.setLevel(mc.level);
                dispatcher.prepare(behind);
                check(dispatcher.tryExtractRenderState(sign, 0, null, false) == null, "Offscreen sign must be culled");
                FTConfig.signCulling = false;
                check(dispatcher.tryExtractRenderState(sign, 0, null, false) != null, "Sign culling toggle must restore state");
                var beacon = new BeaconBlockEntity(BlockPos.containing(behind), mc.level.getBlockState(BEACON));
                beacon.setLevel(mc.level);
                check(dispatcher.tryExtractRenderState(beacon, 0, null, true) == null, "Offscreen beacon must be culled");
                FTConfig.beaconCulling = false;
                check(dispatcher.tryExtractRenderState(beacon, 0, null, true) != null, "Beacon culling toggle must restore state");
                reset();
                dispatcher.prepare(camera.position());
            });
        } finally {
            context.runOnClient(mc -> reset());
        }
    }
}
