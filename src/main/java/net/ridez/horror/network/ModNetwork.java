package net.ridez.horror.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.client.TraderTalkClient;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.item.custom.ToyGunItem;
import net.ridez.horror.item.custom.TacticalVestItem;
import net.ridez.horror.menu.TacticalVestMenu;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

// The mod's network channel: messages between a player's game and the server.
// - Toy Gun: the reload key was pressed, right-click toggled the scope, or left-click fired it (the server checks
//   the player really holds the gun, loaded to fire, before doing anything).
// - Tactical Vest: the "Open Tactical Vest" key was pressed (the server opens its pockets if one is worn).
// - Traders: the server tells the player's game to show the Talk / Trade (/ Quest) choice for the trader they
//   right-clicked; the game answers with the choice (Trade: the server opens the trades), that they agreed to the
//   quest in its conversation (Start Quest), or that they've walked away (Leave: the trader is let go).
// - Quests: the quest menu's key was pressed (the server answers with where every quest stands, and where each
//   character lives, and the menu opens with it).
// - Avolition: the server tells a player's game to fade to black (they fell off a path and are being put back); the
//   boy's screen (Talk, Finish) opened, and its Finish pressed (the jack-in-the-box can be taken).
public class ModNetwork {
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "main"))
            .networkProtocolVersion(1)
            .simpleChannel()
            .messageBuilder(ToyGunAction.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ToyGunAction::encode)
            .decoder(ToyGunAction::decode)
            .consumerMainThread(ToyGunAction::handle)
            .add()
            .messageBuilder(VestAction.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(VestAction::encode)
            .decoder(VestAction::decode)
            .consumerMainThread(VestAction::handle)
            .add()
            .messageBuilder(TraderAction.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(TraderAction::encode)
            .decoder(TraderAction::decode)
            .consumerMainThread(TraderAction::handle)
            .add()
            .messageBuilder(QuestRequest.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(QuestRequest::encode)
            .decoder(QuestRequest::decode)
            .consumerMainThread(QuestRequest::handle)
            .add()
            .messageBuilder(QuestData.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(QuestData::encode)
            .decoder(QuestData::decode)
            .consumerMainThread(QuestData::handle)
            .add()
            .messageBuilder(OpenTraderChoice.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenTraderChoice::encode)
            .decoder(OpenTraderChoice::decode)
            .consumerMainThread(OpenTraderChoice::handle)
            .add()
            .messageBuilder(OpenJackBox.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenJackBox::encode)
            .decoder(OpenJackBox::decode)
            .consumerMainThread(OpenJackBox::handle)
            .add()
            .messageBuilder(JackBoxFinish.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(JackBoxFinish::encode)
            .decoder(JackBoxFinish::decode)
            .consumerMainThread(JackBoxFinish::handle)
            .add()
            .messageBuilder(AvolitionFade.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AvolitionFade::encode)
            .decoder(AvolitionFade::decode)
            .consumerMainThread(AvolitionFade::handle)
            .add();

    // Builds the channel (called once while the mod loads).
    public static void register() {
    }

    public static void sendToServer(Object pMessage) {
        CHANNEL.send(pMessage, PacketDistributor.SERVER.noArg());
    }

    public static void sendToPlayer(ServerPlayer pPlayer, Object pMessage) {
        CHANNEL.send(pMessage, PacketDistributor.PLAYER.with(pPlayer));
    }

    public enum ToyGunAction {
        RELOAD, FIRE, SCOPE;

        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeEnum(this);
        }

        static ToyGunAction decode(FriendlyByteBuf pBuf) {
            return pBuf.readEnum(ToyGunAction.class);
        }

        void handle(CustomPayloadEvent.Context pContext) {
            ServerPlayer player = pContext.getSender();
            if (player == null) {
                return;
            }
            switch (this) {
                case RELOAD -> ToyGunItem.startReload(player);
                case FIRE -> ToyGunItem.fire(player);
                case SCOPE -> ToyGunItem.toggleScope(player);
            }
        }
    }

    public enum VestAction {
        OPEN;

        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeEnum(this);
        }

        static VestAction decode(FriendlyByteBuf pBuf) {
            return pBuf.readEnum(VestAction.class);
        }

        void handle(CustomPayloadEvent.Context pContext) {
            ServerPlayer player = pContext.getSender();
            if (player == null || !player.isAlive()) {
                return;
            }
            ItemStack vest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (vest.getItem() instanceof TacticalVestItem) {
                player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TacticalVestMenu(id, inventory, TacticalVestItem.open(vest), vest),
                        vest.getHoverName()));
            }
        }
    }

    public record TraderAction(int entityId, Choice choice) {
        public enum Choice {
            TRADE, LEAVE, START_QUEST
        }

        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeVarInt(this.entityId);
            pBuf.writeEnum(this.choice);
        }

        static TraderAction decode(FriendlyByteBuf pBuf) {
            return new TraderAction(pBuf.readVarInt(), pBuf.readEnum(Choice.class));
        }

        void handle(CustomPayloadEvent.Context pContext) {
            ServerPlayer player = pContext.getSender();
            if (player != null && player.level().getEntity(this.entityId) instanceof TraderEntity trader) {
                switch (this.choice) {
                    case TRADE -> trader.startTrading(player);
                    case LEAVE -> trader.stopTalking(player);
                    case START_QUEST -> trader.startQuest(player);
                }
            }
        }
    }

    // Avolition: the boy was right-clicked; open his screen (Talk, Finish).
    public record OpenJackBox(int entityId) {
        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeVarInt(this.entityId);
        }

        static OpenJackBox decode(FriendlyByteBuf pBuf) {
            return new OpenJackBox(pBuf.readVarInt());
        }

        void handle(CustomPayloadEvent.Context pContext) {
            net.ridez.horror.client.JackBoxScreen.open(this.entityId);   // (only ever handled in the player's game)
        }
    }

    // ...and its Finish pressed: the jack-in-the-box beside him can be picked up now.
    public record JackBoxFinish(int entityId) {
        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeVarInt(this.entityId);
        }

        static JackBoxFinish decode(FriendlyByteBuf pBuf) {
            return new JackBoxFinish(pBuf.readVarInt());
        }

        void handle(CustomPayloadEvent.Context pContext) {
            ServerPlayer player = pContext.getSender();
            if (player != null && player.level().getEntity(this.entityId) instanceof net.ridez.horror.entity.custom.UnnamedChildEntity child
                    && player.distanceToSqr(child) < 100 && player.level() instanceof net.minecraft.server.level.ServerLevel level) {
                net.ridez.horror.entity.custom.JackBoxEntity.unlock(level);
            }
        }
    }

    // Avolition: the player fell off a path; their screen fades to black while they're put back at the start.
    public enum AvolitionFade {
        FALL;

        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeEnum(this);
        }

        static AvolitionFade decode(FriendlyByteBuf pBuf) {
            return pBuf.readEnum(AvolitionFade.class);
        }

        void handle(CustomPayloadEvent.Context pContext) {
            net.ridez.horror.client.AvolitionFade.start();          // (only ever handled in the player's game)
        }
    }

    public record OpenTraderChoice(int entityId, boolean trades, boolean quest) {
        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeVarInt(this.entityId);
            pBuf.writeBoolean(this.trades);
            pBuf.writeBoolean(this.quest);
        }

        static OpenTraderChoice decode(FriendlyByteBuf pBuf) {
            return new OpenTraderChoice(pBuf.readVarInt(), pBuf.readBoolean(), pBuf.readBoolean());
        }

        void handle(CustomPayloadEvent.Context pContext) {
            TraderTalkClient.openChoice(this.entityId, this.trades, this.quest);   // (only ever handled in the player's game)
        }
    }

    public enum QuestRequest {
        OPEN;

        void encode(FriendlyByteBuf pBuf) {
            pBuf.writeEnum(this);
        }

        static QuestRequest decode(FriendlyByteBuf pBuf) {
            return pBuf.readEnum(QuestRequest.class);
        }

        void handle(CustomPayloadEvent.Context pContext) {
            ServerPlayer player = pContext.getSender();
            if (player != null) {
                sendToPlayer(player, new QuestData(net.ridez.horror.quest.QuestBook.states(player.server)));
            }
        }
    }

    public record QuestData(java.util.List<net.ridez.horror.quest.QuestBook.SubState> states) {
        void encode(FriendlyByteBuf pBuf) {
            net.ridez.horror.quest.QuestBook.write(pBuf, this.states);
        }

        static QuestData decode(FriendlyByteBuf pBuf) {
            return new QuestData(net.ridez.horror.quest.QuestBook.read(pBuf));
        }

        void handle(CustomPayloadEvent.Context pContext) {
            net.ridez.horror.client.QuestClient.open(this.states);           // (only ever handled in the player's game)
        }
    }
}
