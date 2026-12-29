package com.qualityofcraft;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Finds the blocks you pick in the chunks around you, so Overlay can show them through walls. */
public final class BlockEsp {
    record Found(BlockPos pos, Marks.Mark mark) {}

    private static final long BUDGET = 2_000_000; // ns of searching a tick, so the game stays smooth
    private static final int CHUNK_LIMIT = 4096, SHOWN_LIMIT = 1000;

    public static boolean active;
    static final Marks marks = new Marks("minecraft:deepslate_diamond_ore=55FFFF,minecraft:diamond_ore=55FFFF");
    static List<Found> shown = List.of(); // the closest ones

    private static final Long2ObjectMap<LongArrayList> chunks = new Long2ObjectOpenHashMap<>();
    private static final Map<Block, Marks.Mark> wanted = new IdentityHashMap<>();
    private static List<ChunkPos> order = List.of(); // offsets from your chunk, closest first
    private static ClientLevel world;
    private static int version = -1, radius = -1, next, ticks;

    private BlockEsp() {}

    public static void toggle() {
        active = !active;
        version = -1; // start over
    }

    public static void tick(Minecraft client) {
        if (!active || client.player == null || client.level == null) {
            forget();
            return;
        }
        if (client.level != world || version != marks.version) {
            forget();
            world = client.level;
            version = marks.version;
            wanted.clear();
            marks.all.forEach((id, mark) -> {
                Identifier key = Identifier.tryParse(id);
                if (key != null && BuiltInRegistries.BLOCK.containsKey(key)) wanted.put(BuiltInRegistries.BLOCK.getValue(key), mark);
            });
        }
        if (wanted.isEmpty()) return;
        if (radius != client.options.getEffectiveRenderDistance()) {
            radius = client.options.getEffectiveRenderDistance();
            List<ChunkPos> spots = new ArrayList<>();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) spots.add(new ChunkPos(x, z));
            }
            spots.sort(Comparator.comparingInt(spot -> spot.x() * spot.x() + spot.z() * spot.z()));
            order = spots;
            next = 0;
        }

        // Keep going around the chunks, so new and changed blocks turn up within a second or so
        ChunkPos center = client.player.chunkPosition();
        long end = System.nanoTime() + BUDGET;
        for (int i = 0; i < order.size() && System.nanoTime() < end; i++) {
            ChunkPos spot = order.get(next);
            next = (next + 1) % order.size();
            search(center.x() + spot.x(), center.z() + spot.z());
        }
        if (ticks++ % 5 == 0) chooseShown(center, client.player.blockPosition());
    }

    private static void forget() {
        if (!chunks.isEmpty()) chunks.clear();
        shown = List.of();
        next = 0;
    }

    private static void search(int x, int z) {
        long key = ChunkPos.pack(x, z);
        LevelChunk chunk = world.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
        LongArrayList found = null;
        LevelChunkSection[] sections = chunk == null ? new LevelChunkSection[0] : chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            // The quick check only looks at which kinds of block are in there
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(state -> wanted.containsKey(state.getBlock()))) continue;
            int bottom = world.getSectionYFromSectionIndex(i) << 4;
            for (int j = 0; j < 4096; j++) {
                BlockState state = sections[i].getBlockState(j & 15, j >> 8, j >> 4 & 15);
                if (!wanted.containsKey(state.getBlock())) continue;
                if (found == null) found = new LongArrayList();
                if (found.size() >= CHUNK_LIMIT) break;
                found.add(BlockPos.asLong((x << 4) + (j & 15), bottom + (j >> 8), (z << 4) + (j >> 4 & 15)));
            }
        }
        if (found == null) chunks.remove(key);
        else chunks.put(key, found);
    }

    private static void chooseShown(ChunkPos center, BlockPos you) {
        chunks.keySet().removeIf((long key) -> Math.abs(ChunkPos.getX(key) - center.x()) > radius
                || Math.abs(ChunkPos.getZ(key) - center.z()) > radius);
        List<Found> list = new ArrayList<>();
        for (ChunkPos spot : order) {
            LongArrayList found = chunks.get(ChunkPos.pack(center.x() + spot.x(), center.z() + spot.z()));
            if (found == null) continue;
            List<BlockPos> here = new ArrayList<>(found.size());
            for (int i = 0; i < found.size(); i++) here.add(BlockPos.of(found.getLong(i)));
            if (list.size() + here.size() > SHOWN_LIMIT) {
                here.sort(Comparator.comparingDouble(pos -> pos.distSqr(you)));
            }
            for (BlockPos pos : here) {
                Marks.Mark mark = wanted.get(world.getBlockState(pos).getBlock()); // it may be gone by now
                if (mark != null) list.add(new Found(pos, mark));
                if (list.size() >= SHOWN_LIMIT) break;
            }
            if (list.size() >= SHOWN_LIMIT) break;
        }
        shown = list;
    }
}
