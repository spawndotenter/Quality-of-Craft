package com.qualityofcraft;

import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.model.BlockStateModel;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;

/** Hides ordinary blocks, or makes them see-through, so ores show. Only changes what you see. */
public final class XRay {
    public static volatile boolean active; // chunks are built on other threads

    // Besides anything called "..._ore". Chests and other special blocks always stay visible.
    private static final Set<String> VALUABLE = Set.of("ancient_debris", "gilded_blackstone",
            "raw_iron_block", "raw_copper_block", "raw_gold_block", "coal_block", "iron_block", "gold_block",
            "diamond_block", "emerald_block", "lapis_block", "redstone_block", "netherite_block",
            "budding_amethyst", "spawner", "trial_spawner", "vault", "end_portal_frame");

    private XRay() {}

    public static void toggle() {
        active = !active;
        rebuild();
    }

    /** Blocks are baked into chunks, so any change needs the chunks around you built again. */
    static void rebuild() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != null) client.worldRenderer.reload();
    }

    /** On, and actually hiding something. */
    public static boolean hiding() {
        return active && Config.xrayTransparency > 0;
    }

    public static boolean hidesLiquids() {
        return hiding() && !Config.xrayLiquids;
    }

    static boolean shows(Block block) {
        String name = Registries.BLOCK.getId(block).getPath();
        return name.endsWith("_ore") || VALUABLE.contains(name);
    }

    /** Wraps every block's model once, as the game loads its resources. */
    static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register(
                (model, context) -> new Model(model, shows(context.state().getBlock()))));
    }

    private static final class Model extends WrapperBlockStateModel {
        private final boolean shown;

        Model(BlockStateModel model, boolean shown) {
            super(model);
            this.shown = shown;
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockRenderView world, BlockPos pos, BlockState state,
                Random random, Predicate<Direction> cullTest) {
            if (!hiding()) {
                super.emitQuads(emitter, world, pos, state, random, cullTest);
            } else if (shown) { // every side, at full brightness
                emitter.pushTransform(quad -> {
                    quad.cullFace(null);
                    quad.emissive(true);
                    quad.ambientOcclusion(TriState.FALSE);
                    return true;
                });
                super.emitQuads(emitter, world, pos, state, random, side -> false);
                emitter.popTransform();
            } else if (Config.xrayTransparency < 100) {
                int alpha = (100 - Config.xrayTransparency) * 255 / 100 << 24;
                emitter.pushTransform(quad -> {
                    for (int i = 0; i < 4; i++) quad.color(i, quad.color(i) & 0xFFFFFF | alpha);
                    quad.renderLayer(BlockRenderLayer.TRANSLUCENT);
                    return true;
                });
                super.emitQuads(emitter, world, pos, state, random, cullTest);
                emitter.popTransform();
            }
        }

        @Override
        public Object createGeometryKey(BlockRenderView world, BlockPos pos, BlockState state,
                Random random) {
            return hiding() ? null : super.createGeometryKey(world, pos, state, random);
        }
    }
}
