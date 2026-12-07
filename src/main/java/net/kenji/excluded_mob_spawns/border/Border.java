package net.kenji.excluded_mob_spawns.border;

import net.kenji.excluded_mob_spawns.api.MobSpawnBorderApi;
import net.kenji.excluded_mob_spawns.api.SpawnControlLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A completed border: an ordered loop of torch positions of one border type. Immutable. */
public final class Border {
    private final UUID id;
    private final ResourceLocation type;
    private final List<BlockPos> points;
    private final BorderShape shape;
    private SpawnControlLevel cachedLevel;
    private boolean levelResolved;

    public Border(UUID id, ResourceLocation type, List<BlockPos> points) {
        this.id = id;
        this.type = type;
        this.points = List.copyOf(points);
        this.shape = BorderShape.of(this.points);
    }

    public UUID getId() { return id; }

    /** Registry id of the torch block this border is made of. */
    public ResourceLocation getType() { return type; }

    public List<BlockPos> getPoints() { return points; }

    public BorderShape getShape() { return shape; }

    public boolean contains(int x, int z) {
        return shape.contains(x, z);
    }

    public boolean hasPoint(BlockPos pos) {
        return points.contains(pos);
    }

    /** Null if the torch block for this border type no longer exists (e.g. an addon was removed). */
    public SpawnControlLevel getSpawnControlLevel() {
        if (!levelResolved) {
            cachedLevel = MobSpawnBorderApi.getLevelForType(type);
            levelResolved = true;
        }
        return cachedLevel;
    }

    public Border withPoints(List<BlockPos> newPoints) {
        return new Border(id, type, newPoints);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Type", type.toString());
        long[] packed = new long[points.size()];
        for (int i = 0; i < packed.length; i++) packed[i] = points.get(i).asLong();
        tag.put("Points", new LongArrayTag(packed));
        return tag;
    }

    /** Null if the stored type id is malformed. */
    @javax.annotation.Nullable
    public static Border load(CompoundTag tag) {
        List<BlockPos> pts = new ArrayList<>();
        for (long l : tag.getLongArray("Points")) pts.add(BlockPos.of(l));
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("Type"));
        return type == null ? null : new Border(tag.getUUID("Id"), type, pts);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeResourceLocation(type);
        writePoints(buf, points);
    }

    public static Border read(FriendlyByteBuf buf) {
        return new Border(buf.readUUID(), buf.readResourceLocation(), readPoints(buf));
    }

    public static void writePoints(FriendlyByteBuf buf, List<BlockPos> pts) {
        buf.writeVarInt(pts.size());
        for (BlockPos p : pts) buf.writeBlockPos(p);
    }

    public static List<BlockPos> readPoints(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<BlockPos> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) pts.add(buf.readBlockPos());
        return pts;
    }
}
