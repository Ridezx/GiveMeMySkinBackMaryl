package net.ridez.horror.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

// A signpost's memory: where the custom village is (worldgen/OneOffPlaces; in any other dimension, the nearest
// ordinary village), worked out once on the server the first time the post is loaded, and sent to players so the arm
// can point there.
public class SignpostBlockEntity extends BlockEntity {
    private static final int SEARCH_RADIUS = 100;
    @Nullable
    private BlockPos target;
    private boolean searched;

    public SignpostBlockEntity(BlockPos pPos, BlockState pState) {
        super(ModBlockEntities.signpost.get(), pPos, pState);
    }

    @Nullable
    public BlockPos target() {
        return this.target;
    }

    public static void serverTick(Level pLevel, BlockPos pPos, BlockState pState, SignpostBlockEntity pPost) {
        if (pPost.searched || !(pLevel instanceof ServerLevel level)) {
            return;
        }
        pPost.searched = true;
        pPost.target = level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                ? net.ridez.horror.worldgen.OneOffPlaces.where(level.getServer().overworld(), "custom_village")
                : level.findNearestMapStructure(StructureTags.VILLAGE, pPos, SEARCH_RADIUS, false);
        pPost.setChanged();
        level.sendBlockUpdated(pPos, pState, pState, 3);
    }

    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(pTag, pRegistries);
        pTag.putBoolean("Searched", this.searched);
        if (this.target != null) {
            pTag.putLong("Target", this.target.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);
        this.searched = pTag.getBoolean("Searched");
        this.target = pTag.contains("Target") ? BlockPos.of(pTag.getLong("Target")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        return this.saveWithoutMetadata(pRegistries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(2.0, 0, 2.0).expandTowards(0, 2.5, 0);
    }
}
