package net.ridez.horror.worldgen.house;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.saveddata.SavedData;

// The world's record of the unnamed man's house (kept with the Overworld): the house's piece as it was placed (so its
// interior can be rebuilt), where players start in it and where the world's spawn was moved to, and which interior
// it has (UnnamedHousePiece.NORMAL or GRIEF).
public class HouseData extends SavedData {
    private CompoundTag piece;
    private BlockPos start, front;
    private Direction inward = Direction.SOUTH;
    private int version;
    private boolean spawnMoved;
    private boolean timeStarted;
    private boolean introDone;                // (the opening: the front door locked and the stairs barred until it's done)              // (time stands still at sunset until the player has talked to him)

    public static HouseData get(MinecraftServer pServer) {
        return get(pServer.overworld());
    }

    static HouseData get(net.minecraft.server.level.ServerLevel pOverworld) {
        return pOverworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(HouseData::new, HouseData::load, null), "horrormod_house");
    }

    // The house was placed (called by each chunk it's built in; only the first counts).
    synchronized void found(UnnamedHousePiece pPiece, MinecraftServer pServer) {
        if (this.piece != null) {
            return;
        }
        this.piece = pPiece.createTag(StructurePieceSerializationContext.fromLevel(pServer.overworld()));
        this.box = null;
        this.start = pPiece.worldAt(UnnamedHousePiece.START);
        this.front = pPiece.worldAt(UnnamedHousePiece.FRONT);
        this.inward = pPiece.inward();
        this.setDirty();
    }

    public boolean placed() {
        return this.piece != null;
    }

    UnnamedHousePiece piece() {
        return new UnnamedHousePiece(this.piece);
    }

    private net.minecraft.world.level.levelgen.structure.BoundingBox box;

    // the house's whole plot, yard and grief floors included (null until it's built)
    public net.minecraft.world.level.levelgen.structure.BoundingBox box() {
        if (this.box == null && this.piece != null) this.box = this.piece().getBoundingBox();
        return this.box;
    }

    public BlockPos start() {
        return this.start;
    }

    BlockPos front() {
        return this.front;
    }

    Direction inward() {
        return this.inward;
    }

    public int version() {
        return this.version;
    }

    void setVersion(int pVersion) {
        this.version = pVersion;
        this.setDirty();
    }

    boolean spawnMoved() {
        return this.spawnMoved;
    }

    public boolean introDone() {
        return this.introDone;
    }

    public void markIntroDone() {
        this.introDone = true;
        this.setDirty();
    }

    public boolean timeStarted() {
        return this.timeStarted;
    }

    public void markTimeStarted() {
        this.timeStarted = true;
        this.setDirty();
    }

    void markSpawnMoved() {
        this.spawnMoved = true;
        this.setDirty();
    }

    static HouseData load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        HouseData data = new HouseData();
        if (pTag.contains("Piece")) {
            data.piece = pTag.getCompound("Piece");
            data.start = BlockPos.of(pTag.getLong("Start"));
            data.front = BlockPos.of(pTag.getLong("Front"));
            data.inward = Direction.from2DDataValue(pTag.getInt("Inward"));
        }
        data.version = pTag.getInt("Version");
        data.spawnMoved = pTag.getBoolean("SpawnMoved");
        data.timeStarted = !pTag.contains("TimeStarted") || pTag.getBoolean("TimeStarted");   // (older worlds: running)
        data.introDone = !pTag.contains("IntroDone") || pTag.getBoolean("IntroDone");         // (older worlds: done)
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        if (this.piece != null) {
            pTag.put("Piece", this.piece);
            pTag.putLong("Start", this.start.asLong());
            pTag.putLong("Front", this.front.asLong());
            pTag.putInt("Inward", this.inward.get2DDataValue());
        }
        pTag.putInt("Version", this.version);
        pTag.putBoolean("SpawnMoved", this.spawnMoved);
        pTag.putBoolean("TimeStarted", this.timeStarted);
        pTag.putBoolean("IntroDone", this.introDone);
        return pTag;
    }
}
