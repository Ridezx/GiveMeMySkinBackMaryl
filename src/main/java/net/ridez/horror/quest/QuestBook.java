package net.ridez.horror.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.ridez.horror.entity.CharacterData;

import java.util.ArrayList;
import java.util.List;

// The quests, as the quest menu (J) shows them: main quests, each with its subquests. Starting a main quest starts
// all its subquests; it's finished once they all are. Where each stands, and where each character lives (the village
// they were found in), comes from the world's records (CharacterData), shared by every player.
// (Only Gustav's Quest can be played so far; the others show as not started until they're built.)
public final class QuestBook {
    public record Quest(String id, List<Sub> subs) {
    }

    // A subquest: its id (its name and description are lang keys built from it), and the character it belongs to.
    public record Sub(String id, String character) {
    }

    public static final List<Quest> QUESTS = List.of(
            new Quest("unnamed_man", List.of(new Sub("walter", "walter"), new Sub("gustav", "gustav"), new Sub("lucas", "frank"),
                    new Sub("peter", "peter"), new Sub("bjorn", "bjorn"), new Sub("king", "king"))));

    // How a subquest stands, and where its character is, as sent to a player's game.
    public record SubState(String id, CharacterData.QuestState state, boolean found, BlockPos village) {
        void write(FriendlyByteBuf pBuf) {
            pBuf.writeUtf(this.id);
            pBuf.writeEnum(this.state);
            pBuf.writeBoolean(this.found);
            pBuf.writeBlockPos(this.village);
        }

        static SubState read(FriendlyByteBuf pBuf) {
            return new SubState(pBuf.readUtf(), pBuf.readEnum(CharacterData.QuestState.class), pBuf.readBoolean(), pBuf.readBlockPos());
        }
    }

    public static List<SubState> states(MinecraftServer pServer) {
        CharacterData data = CharacterData.get(pServer);
        List<SubState> states = new ArrayList<>();
        for (Quest quest : QUESTS) {
            for (Sub sub : quest.subs()) {
                Long village = data.villageOf(sub.character());
                boolean found = village != null && data.living(sub.character()) != null;
                states.add(new SubState(sub.id(), data.quest(sub.character()), found, found ? BlockPos.of(village) : BlockPos.ZERO));
            }
        }
        return states;
    }

    public static void write(FriendlyByteBuf pBuf, List<SubState> pStates) {
        pBuf.writeVarInt(pStates.size());
        pStates.forEach(s -> s.write(pBuf));
    }

    public static List<SubState> read(FriendlyByteBuf pBuf) {
        int n = pBuf.readVarInt();
        List<SubState> states = new ArrayList<>();
        for (int i = 0; i < n; i++) states.add(SubState.read(pBuf));
        return states;
    }

    private QuestBook() {
    }
}
