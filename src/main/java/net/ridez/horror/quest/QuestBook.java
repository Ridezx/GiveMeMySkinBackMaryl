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
// A main quest is started (for now) by its Start button in the quest menu (later, by a cutscene); its subquests then
// become available, each started by its character (the Quest button when you talk to them): Walter's (the pizza on his
// roof) and Gustav's (the dress) so far; the rest say they're not implemented yet.
// The main quests' own states go to the menu as well, as entries under their own ids.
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

    // The characters (the quest book's Subjects), in its order. Until a player has met one (talked to them) or found
    // them (been to their village while they live there) they're a question mark.
    public static final List<String> SUBJECTS = List.of("walter", "gustav", "frank", "peter", "bjorn", "mother", "king");

    // The main quest everyone's on (for now, the one), started from the quest menu.
    public static final String MAIN = "unnamed_man";

    public static boolean mainStarted(MinecraftServer pServer) {
        return CharacterData.get(pServer).quest(MAIN) != CharacterData.QuestState.NOT_STARTED;
    }

    public static void startMain(MinecraftServer pServer) {
        CharacterData data = CharacterData.get(pServer);
        if (data.quest(MAIN) == CharacterData.QuestState.NOT_STARTED) {
            data.setQuest(MAIN, CharacterData.QuestState.STARTED);
            pServer.getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.translatable("quest.horrormod.unnamed_man.started"), false);
        }
    }

    public static List<SubState> states(MinecraftServer pServer) {
        CharacterData data = CharacterData.get(pServer);
        List<SubState> states = new ArrayList<>();
        for (String subject : SUBJECTS) {                               // (the Subjects: met or found yet, and where they live)
            Long village = data.villageOf(subject);
            boolean home = village != null && data.living(subject) != null;
            states.add(new SubState("subject:" + subject, data.quest(subject), home || data.met(subject), home ? BlockPos.of(village) : BlockPos.ZERO));
        }
        for (Quest quest : QUESTS) {
            states.add(new SubState(quest.id(), data.quest(quest.id()), false, BlockPos.ZERO));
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
