package net.ridez.horror.dimension;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.entity.custom.JackBoxEntity;
import net.ridez.horror.entity.custom.SkinwalkerEntity;
import net.ridez.horror.entity.custom.UnnamedChildEntity;
import net.ridez.horror.network.ModNetwork;
import net.ridez.horror.quest.EndingPoints;

import java.util.UUID;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// Avolition's bad ending (see design.md, Endings): a player headed for it winds the jack-in-the-box, its evil jack
// pops, and the unnamed man, the boy on his throne, speaks (his lines as subtitles, LINES), breaks down chanting that
// he's sorry while his voice distorts (CHANT), the whole heaven side (the long path, its landing, the doorway of
// light) crumbles and falls into the void, from the doorway back towards the plaza (only the gatehouse's portal is
// left), he turns into a Skinwalker, "run" comes up in red, and it screams and hunts the player, who has to
// get to the portal (to Hell: the final fight, to come). Caught (it can't kill them here), or falling off, they're put
// back at the start of the path with the Skinwalker back by the throne (a placeholder until the user decides; see
// design.md). Kept in Avolition's saved data (who it's for, how far it's got, the doorway closed, the boy gone).
public final class AvolitionFinale {
    private static final String SPEAKER = "entity.horrormod.unnamed_child";
    // (when each line starts, in ticks from the jack popping, how long it stays up, and what's said)
    private static final Object[][] LINES = {
            {30, 130, "I always knew that if I stayed complacent, I'd become irredeemable. But to put you through that..."},
            {165, 110, "I knew I should've been better. Your mother always beat that into me..."},
            {285, 130, "I'm so sorry. I'm so fucking sorry. My boy... I love you, I always will."}};
    private static final int CHANT_START = 430, CHANT_EACH = 30, CHANT_TIMES = 8;
    // (the heaven side crumbles for CRUMBLE_TICKS from the doorway back towards the plaza; its ground goes as it ends)
    public static final int CRUMBLE_TICKS = 200;
    // (the crumbling starts with the first "I'm sorry"; the lightning and his turning only once it's all fallen and the
    // chant is over)
    private static final int CHANT_END = CHANT_START + CHANT_EACH * CHANT_TIMES, CRUMBLE = CHANT_START;
    private static final int TURN = Math.max(CRUMBLE + CRUMBLE_TICKS, CHANT_END) + 30;
    private static final int REHUNT_DELAY = 60;                                  // (after a catch, before it hunts again)

    private AvolitionFinale() {
    }

    public enum Stage {NONE, SPEAKING, CHASE, DONE}

    static final class State extends SavedData {
        Stage stage = Stage.NONE;
        long started, rehuntAt = -1;
        UUID player;
        boolean doorwayClosed;

        static State load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            State s = new State();
            s.stage = Stage.valueOf(pTag.getString("Stage").isEmpty() ? "NONE" : pTag.getString("Stage"));
            s.started = pTag.getLong("Started");
            s.player = pTag.hasUUID("Player") ? pTag.getUUID("Player") : null;
            s.doorwayClosed = pTag.getBoolean("DoorwayClosed");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            pTag.putString("Stage", this.stage.name());
            pTag.putLong("Started", this.started);
            if (this.player != null) {
                pTag.putUUID("Player", this.player);
            }
            pTag.putBoolean("DoorwayClosed", this.doorwayClosed);
            return pTag;
        }
    }

    static State state(ServerLevel pLevel) {
        return pLevel.getDataStorage().computeIfAbsent(new SavedData.Factory<>(State::new, State::load, null), "horrormod_avolition_finale");
    }

    // Has it begun (the evil jack popped)? From then the heaven path is walled off where it leaves the plaza.
    public static boolean begun(ServerLevel pLevel) {
        return state(pLevel).stage != Stage.NONE;
    }

    public static boolean doorwayClosed(ServerLevel pLevel) {
        return state(pLevel).doorwayClosed;
    }

    // The boy is gone (turned) from the chase on.
    public static boolean boyGone(ServerLevel pLevel) {
        Stage stage = state(pLevel).stage;
        return stage == Stage.CHASE || stage == Stage.DONE;
    }

    // A jack-in-the-box was wound till it popped: in Avolition, by the throne's own box (taken from its stand), for a
    // player headed for the bad ending, it begins.
    public static void jackPopped(ServerPlayer pPlayer) {
        if (!(pPlayer.level() instanceof ServerLevel level) || !Avolition.isIn(level) || EndingPoints.good(pPlayer)
                || CharacterData.get(level.getServer()).quest(JackBoxEntity.QUEST) != CharacterData.QuestState.DONE) {
            return;
        }
        start(level, pPlayer);
        if (Avolition.onHeavenSide(pPlayer.getX(), pPlayer.getZ())) {     // (popped out on the heaven side: back to the throne)
            pPlayer.teleportTo(level, PLAZA_X, FLOOR, PLAZA_Z + 4, 180.0F, 0.0F);
        }
    }

    static void start(ServerLevel pLevel, ServerPlayer pPlayer) {
        State s = state(pLevel);
        if (s.stage != Stage.NONE) {
            return;
        }
        s.stage = Stage.SPEAKING;
        s.started = pLevel.getGameTime();
        s.player = pPlayer.getUUID();
        s.setDirty();
        Avolition.wallHeavenPath(pLevel, true);                         // (no running for the light now)
        for (ServerPlayer player : pLevel.players()) {
            ModNetwork.sendToPlayer(player, ModNetwork.FinaleEffect.WALL);
        }
    }

    // Every tick in Avolition.
    static void tick(ServerLevel pLevel) {
        State s = state(pLevel);
        if (s.stage == Stage.NONE || s.stage == Stage.DONE) {
            return;
        }
        ServerPlayer player = s.player == null ? null : pLevel.getServer().getPlayerList().getPlayer(s.player);
        if (player == null || player.level() != pLevel) {
            if (s.stage == Stage.CHASE && player != null && AvolitionEnding.HELL.isIn(player.level())) {
                s.stage = Stage.DONE;                                   // (they made it through the portal)
                pLevel.getEntities(ModEntities.skinwalker.get(), e -> true).forEach(e -> e.discard());
                s.setDirty();
            }
            return;
        }
        long t = pLevel.getGameTime() - s.started;
        if (s.stage == Stage.SPEAKING) {
            for (Object[] line : LINES) {
                if (t == (int) line[0]) {
                    ModNetwork.sendToPlayer(player, new ModNetwork.FinaleSubtitle(SPEAKER, (String) line[2], (int) line[1], 0.0F));
                }
            }
            for (int k = 0; k < CHANT_TIMES; k++) {                     // (crying, sorry over and over, the voice going)
                if (t == CHANT_START + (long) k * CHANT_EACH) {
                    ModNetwork.sendToPlayer(player, new ModNetwork.FinaleSubtitle(SPEAKER, "I'm sorry...", CHANT_EACH + 6,
                            (float) k / (CHANT_TIMES - 1)));
                }
            }
            if (t == CRUMBLE) {
                s.doorwayClosed = true;
                Avolition.wallDoorway(pLevel, true);
                ModNetwork.sendToPlayer(player, ModNetwork.FinaleEffect.HEAVEN_CRUMBLES);
                s.setDirty();
            }
            if (t == CRUMBLE + CRUMBLE_TICKS) {
                Avolition.dropHeavenSide(pLevel);
            }
            if (t >= TURN && t > CRUMBLE + CRUMBLE_TICKS) {
                net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(pLevel);
                if (bolt != null) {                                     // (a lightning strike on the throne: only seen and heard)
                    bolt.moveTo(CHAIR_X, FLOOR + DAIS_H, CHAIR_Z);
                    bolt.setVisualOnly(true);
                    pLevel.addFreshEntity(bolt);
                }
                pLevel.getEntities(ModEntities.unnamed_child.get(), e -> true).forEach(UnnamedChildEntity::discard);
                s.stage = Stage.CHASE;
                s.setDirty();
                hunt(pLevel, player);
                ModNetwork.sendToPlayer(player, ModNetwork.FinaleEffect.RUN);
            }
        } else if (s.stage == Stage.CHASE) {
            // (it keeps after the player, and never goes off the edge: if it drops below the paths it's put back)
            for (SkinwalkerEntity skinwalker : pLevel.getEntities(ModEntities.skinwalker.get(), e -> true)) {
                if (skinwalker.getY() < FLOOR - 3) {
                    skinwalker.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                    skinwalker.fallDistance = 0;
                    skinwalker.teleportTo(CHAIR_X, FLOOR + DAIS_H, CHAIR_Z + 1.5);
                }
                if (skinwalker.getTarget() != player && s.rehuntAt < 0) {
                    skinwalker.setTarget(player);
                }
            }
            if (s.rehuntAt >= 0 && pLevel.getGameTime() >= s.rehuntAt) {
                s.rehuntAt = -1;
                hunt(pLevel, player);
            }
            if (pLevel.getEntities(ModEntities.skinwalker.get(), e -> true).isEmpty() && s.rehuntAt < 0) {
                hunt(pLevel, player);
            }
        }
    }

    // The Skinwalker (he, turned) by the throne, screaming and hunting the player.
    private static void hunt(ServerLevel pLevel, ServerPlayer pPlayer) {
        pLevel.getEntities(ModEntities.skinwalker.get(), e -> true).forEach(e -> e.discard());
        SkinwalkerEntity skinwalker = ModEntities.skinwalker.get().create(pLevel);
        if (skinwalker == null) {
            return;
        }
        skinwalker.moveTo(CHAIR_X, FLOOR + DAIS_H, CHAIR_Z + 1.5, 180.0F, 0.0F);
        skinwalker.setPersistenceRequired();
        pLevel.addFreshEntity(skinwalker);
        skinwalker.huntFrom(pPlayer);
    }

    // Caught by it (it can't kill them here) or fallen off during the chase: back to the start of the path, the
    // Skinwalker back by the throne, hunting again after a moment. (A placeholder: see design.md, Endings.)
    static boolean caught(ServerPlayer pPlayer) {
        if (!(pPlayer.level() instanceof ServerLevel level)) {
            return false;
        }
        State s = state(level);
        if (s.stage != Stage.CHASE || !pPlayer.getUUID().equals(s.player)) {
            return false;
        }
        level.getEntities(ModEntities.skinwalker.get(), e -> true).forEach(e -> e.discard());
        s.rehuntAt = level.getGameTime() + REHUNT_DELAY;
        return true;
    }

    // Everything back as it was (testing: /avolitionfinale reset): the doorway open, the boy back, no Skinwalker.
    static void reset(ServerLevel pLevel) {
        State s = state(pLevel);
        s.stage = Stage.NONE;
        s.player = null;
        s.rehuntAt = -1;
        s.doorwayClosed = false;
        s.setDirty();
        Avolition.wallDoorway(pLevel, false);
        Avolition.wallHeavenPath(pLevel, false);
        pLevel.getEntities(ModEntities.skinwalker.get(), e -> true).forEach(e -> e.discard());
        for (ServerPlayer player : pLevel.players()) {
            ModNetwork.sendToPlayer(player, ModNetwork.FinaleEffect.RESET);
        }
    }
}
