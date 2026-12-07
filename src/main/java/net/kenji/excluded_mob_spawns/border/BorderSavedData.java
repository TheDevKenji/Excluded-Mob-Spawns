package net.kenji.excluded_mob_spawns.border;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All completed borders of one dimension. Stored in {@code <world>/<dimension>/data/mobspawnborder_borders.dat},
 * so every dimension keeps its own set.
 *
 * <p>Writes happen on the server thread. Spawn checks may come from world generation threads,
 * so lookups go through an immutable chunk index that is swapped in whole after every change.
 */
public class BorderSavedData extends SavedData {
    public static final String NAME = "mobspawnborder_borders";

    /** Loaded instances, so spawn checks never have to touch DimensionDataStorage off-thread. */
    private static final Map<ResourceKey<Level>, BorderSavedData> LOADED = new ConcurrentHashMap<>();

    private final Map<UUID, Border> borders = new LinkedHashMap<>();
    private volatile Index index = Index.EMPTY;

    public BorderSavedData() {}

    public static BorderSavedData get(ServerLevel level) {
        BorderSavedData data = LOADED.get(level.dimension());
        if (data != null) return data;
        data = level.getDataStorage().computeIfAbsent(BorderSavedData::load, BorderSavedData::new, NAME);
        LOADED.put(level.dimension(), data);
        return data;
    }

    /** Thread-safe lookup for spawn checks. Null until the level has loaded. */
    @Nullable
    public static BorderSavedData getLoaded(ResourceKey<Level> dimension) {
        return LOADED.get(dimension);
    }

    public static void onLevelUnload(ResourceKey<Level> dimension) {
        LOADED.remove(dimension);
    }

    public static void clearAll() {
        LOADED.clear();
    }

    // ---------------------------------------------------------------- queries

    public List<Border> getBorders() {
        return index.all;
    }

    @Nullable
    public Border getBorder(UUID id) {
        return borders.get(id);
    }

    /** Borders whose area covers x/z. Safe to call from any thread. */
    public List<Border> getBordersAt(int x, int z) {
        Border[] candidates = index.byChunk.get(ChunkPos.asLong(x >> 4, z >> 4));
        if (candidates == null) return Collections.emptyList();
        List<Border> out = new ArrayList<>(1);
        for (Border b : candidates) {
            if (b.contains(x, z)) out.add(b);
        }
        return out;
    }

    /** The border of this type that uses the torch at pos, if any. */
    @Nullable
    public Border findBorderWithPoint(ResourceLocation type, BlockPos pos) {
        for (Border b : borders.values()) {
            if (b.getType().equals(type) && b.hasPoint(pos)) return b;
        }
        return null;
    }

    // ---------------------------------------------------------------- mutation (server thread)

    public void putBorder(Border border) {
        borders.put(border.getId(), border);
        changed();
    }

    public boolean removeBorder(UUID id) {
        if (borders.remove(id) != null) {
            changed();
            return true;
        }
        return false;
    }

    /**
     * Removes a torch from whatever border of this type uses it. A border left with fewer than
     * three torches can't enclose anything and is deleted.
     *
     * @return true if anything changed
     */
    public boolean removePoint(ResourceLocation type, BlockPos pos) {
        Border b = findBorderWithPoint(type, pos);
        if (b == null) return false;
        List<BlockPos> pts = new ArrayList<>(b.getPoints());
        pts.remove(pos);
        if (pts.size() < 3) {
            borders.remove(b.getId());
        } else {
            borders.put(b.getId(), b.withPoints(pts));
        }
        changed();
        return true;
    }

    private void changed() {
        rebuildIndex();
        setDirty();
    }

    private void rebuildIndex() {
        Long2ObjectMap<List<Border>> tmp = new Long2ObjectOpenHashMap<>();
        for (Border b : borders.values()) {
            BorderShape s = b.getShape();
            if (s.isEmpty()) continue;
            for (int cx = s.minX() >> 4; cx <= s.maxX() >> 4; cx++) {
                for (int cz = s.minZ() >> 4; cz <= s.maxZ() >> 4; cz++) {
                    tmp.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(b);
                }
            }
        }
        Long2ObjectOpenHashMap<Border[]> byChunk = new Long2ObjectOpenHashMap<>(tmp.size());
        for (Long2ObjectMap.Entry<List<Border>> e : tmp.long2ObjectEntrySet()) {
            byChunk.put(e.getLongKey(), e.getValue().toArray(new Border[0]));
        }
        index = new Index(List.copyOf(borders.values()), byChunk);
    }

    // ---------------------------------------------------------------- persistence

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Border b : borders.values()) list.add(b.save());
        tag.put("Borders", list);
        return tag;
    }

    public static BorderSavedData load(CompoundTag tag) {
        BorderSavedData data = new BorderSavedData();
        ListTag list = tag.getList("Borders", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Border b = Border.load(list.getCompound(i));
            if (b == null) continue;
            data.borders.put(b.getId(), b);
        }
        data.rebuildIndex();
        return data;
    }

    private record Index(List<Border> all, Long2ObjectOpenHashMap<Border[]> byChunk) {
        static final Index EMPTY = new Index(List.of(), new Long2ObjectOpenHashMap<>());
    }
}
