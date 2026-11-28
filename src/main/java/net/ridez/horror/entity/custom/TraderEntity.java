package net.ridez.horror.entity.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.network.ModNetwork;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// A trader mob (Gustav, Walter, Frank) built like the wandering trader. Right-clicking one stops it and turns it to
// face the player, who's given a choice (client/TraderChoiceScreen): Talk (a conversation, client/TraderDialogueScreen,
// the lines in assets/horrormod/dialogue/<trader>.json) or Trade (the trades, as before). It stays with them until they
// trade, walk away or close the screens. Like a villager, it runs from zombies, illagers and the rest, and panics when
// hurt, dropping the trade or conversation to do it. Every villager-model character is a TraderEntity, and there's
// only one of each in the world at a time (CharacterEvents). Trades restock once per Minecraft day; all of them are
// there from the start unless a subclass gives the character levels (GustavEntity). Never despawns.
public class TraderEntity extends AbstractVillager {
    private static final long TICKS_PER_DAY = 24000L;
    public static final double MAX_TALK_DISTANCE_SQR = 64.0;
    public static final int HOME_RADIUS = 10;                           // (how far from its building it wanders)
    private final Supplier<List<MerchantOffer>> trades;
    private long lastRestockDay = -1;

    public TraderEntity(EntityType<? extends TraderEntity> type, Level level, Supplier<List<MerchantOffer>> trades) {
        super(type, level);
        this.trades = trades;
    }

    // What a villager runs from, and how close it has to be first (vanilla's VillagerHostilesSensor list).
    private static final Map<EntityType<?>, Float> HOSTILES = Map.ofEntries(
            Map.entry(EntityType.DROWNED, 8.0F), Map.entry(EntityType.EVOKER, 12.0F), Map.entry(EntityType.HUSK, 8.0F),
            Map.entry(EntityType.ILLUSIONER, 12.0F), Map.entry(EntityType.PILLAGER, 15.0F), Map.entry(EntityType.RAVAGER, 12.0F),
            Map.entry(EntityType.VEX, 8.0F), Map.entry(EntityType.VINDICATOR, 10.0F), Map.entry(EntityType.ZOGLIN, 10.0F),
            Map.entry(EntityType.ZOMBIE, 8.0F), Map.entry(EntityType.ZOMBIE_VILLAGER, 8.0F));

    private boolean isScaryUpClose(LivingEntity pEntity) {
        Float distance = HOSTILES.get(pEntity.getType());
        return distance != null && pEntity.distanceToSqr(this) <= distance * distance;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // afraid of what villagers are afraid of: before anything else, even mid-trade or mid-conversation (the trades
        // close when it runs; see TradeWithPlayerGoal.stop)
        this.goalSelector.addGoal(0, new AvoidEntityGoal<>(this, LivingEntity.class, this::isScaryUpClose, 15.0F, 0.5, 0.75,
                EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
        this.goalSelector.addGoal(0, new PanicGoal(this, 0.75));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.4));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.35));
        this.goalSelector.addGoal(5, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player pPlayer, InteractionHand pHand) {
        if (this.isAlive() && !this.isTrading() && !this.isBaby()) {
            if (pHand == InteractionHand.MAIN_HAND) {
                pPlayer.awardStat(Stats.TALKED_TO_VILLAGER);
            }
            if (pPlayer instanceof ServerPlayer player) {
                this.setTradingPlayer(player);                   // (held while they choose or talk: it stops and faces them)
                this.characterData().markMet(this.characterName());   // (now they're known: the quest book shows them)
                ModNetwork.sendToPlayer(player, new ModNetwork.OpenTraderChoice(this.getId(), this.hasTrades(), this.hasQuest()));
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(pPlayer, pHand);
    }

    // The player chose Trade: the trades open, if it's still them it's with and they're still close.
    public void startTrading(ServerPlayer pPlayer) {
        if (!this.isAlive() || (this.isTrading() && this.getTradingPlayer() != pPlayer) || this.distanceToSqr(pPlayer) > MAX_TALK_DISTANCE_SQR) {
            return;
        }
        this.restockIfNewDay();
        this.prepareOffers();
        if (this.getOffers().isEmpty()) {
            this.setTradingPlayer(null);
            return;
        }
        this.setTradingPlayer(pPlayer);
        this.openTradingScreen(pPlayer, this.getDisplayName(), this.tradeLevel());
    }

    // Its home: the village building it was given (see VillageCharacters); it stays near it.
    public void setHome(net.minecraft.core.BlockPos pHome) {
        this.restrictTo(pHome, HOME_RADIUS);
    }

    // This character's name in the world's records (its registry name: "walter", "gustav", ...).
    public String characterName() {
        return EntityType.getKey(this.getType()).getPath();
    }

    protected CharacterData characterData() {
        return CharacterData.get(((ServerLevel) this.level()).getServer());
    }

    // Whether the Trade button shows (not for a character with nothing to trade).
    protected boolean hasTrades() {
        this.prepareOffers();
        return !this.getOffers().isEmpty();
    }

    // Whether the Quest button shows next to Talk and Trade: once the Unnamed Man's quest has started, every character
    // with a subquest in it (QuestBook) offers theirs until it's done (Bjorn's through his mother). (If there's a
    // conversation for it, dialogue/<name>_quest.json, the button opens that; otherwise it starts it straight away.
    // For now the button stands in for the gold exclamation mark the design has over their heads.)
    protected boolean hasQuest() {
        String quest = this.questName();
        return quest != null && net.ridez.horror.quest.QuestBook.mainStarted(((ServerLevel) this.level()).getServer())
                && this.characterData().quest(quest) != CharacterData.QuestState.DONE;
    }

    // Which subquest this character gives (QuestBook's: their own, Bjorn's from his mother), or null.
    protected String questName() {
        String name = this.characterName();
        if (name.equals("mother")) {
            return "bjorn";
        }
        for (net.ridez.horror.quest.QuestBook.Quest q : net.ridez.horror.quest.QuestBook.QUESTS) {
            for (net.ridez.horror.quest.QuestBook.Sub sub : q.subs()) {
                if (sub.character().equals(name) && !name.equals("bjorn")) {
                    return name;
                }
            }
        }
        return null;
    }

    // The player agreed to the quest (in its conversation, or with the Quest button): Walter's starts (the pizza on his
    // roof); the others aren't implemented yet.
    public void startQuest(ServerPlayer pPlayer) {
        String quest = this.questName();
        if (quest == null || !net.ridez.horror.quest.QuestBook.mainStarted(pPlayer.server)) {
            return;
        }
        if (quest.equals("walter")) {
            if (this.characterData().quest(quest) == CharacterData.QuestState.NOT_STARTED) {
                this.characterData().setQuest(quest, CharacterData.QuestState.STARTED);
                pPlayer.server.getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.translatable("quest.horrormod.walter.started"), false);
            }
            return;
        }
        pPlayer.sendSystemMessage(net.minecraft.network.chat.Component.translatable("quest.horrormod.not_implemented"));
    }

    // Before the trades open: a character with levels brings its trades up to date here.
    protected void prepareOffers() {
    }

    // The level shown on the trades (1 when the character has no levels).
    protected int tradeLevel() {
        return 1;
    }

    // Whether trading with this character goes on the Sandman record (dealing with the drug traders does).
    protected boolean countsOnRecord() {
        return true;
    }

    // After every trade (by any player), with the world's count of trades with this character already raised.
    protected void afterTrade(Player pPlayer, MerchantOffer pOffer) {
    }

    // The player closed the choice or the conversation (not the trades: closing those lets the trader go already).
    public void stopTalking(ServerPlayer pPlayer) {
        if (this.getTradingPlayer() == pPlayer && !(pPlayer.containerMenu instanceof MerchantMenu)) {
            this.setTradingPlayer(null);
        }
    }

    // Let go of a player who's gone (left the game, died, or wandered off with the screen somehow still open).
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Player player = this.getTradingPlayer();
        if (player != null && (player.isRemoved() || !player.isAlive() || this.distanceToSqr(player) > MAX_TALK_DISTANCE_SQR * 4)) {
            this.setTradingPlayer(null);
        }
    }

    // Checked when a player opens the trades, so it works no matter how time passed (sleeping, /time set).
    private void restockIfNewDay() {
        long day = this.level().getDayTime() / TICKS_PER_DAY;
        if (day != this.lastRestockDay) {
            this.lastRestockDay = day;
            this.getOffers().forEach(MerchantOffer::resetUses);
        }
    }

    @Override
    protected void updateTrades() {
        this.getOffers().addAll(this.trades.get());
    }

    // Dealing with a trader is a crime the Sandmen never forget: every trade adds to the player's record (see SandmanEntity).
    @Override
    public void notifyTrade(MerchantOffer pOffer) {
        super.notifyTrade(pOffer);
        if (this.getTradingPlayer() != null && !this.getTradingPlayer().isCreative() && this.countsOnRecord()) {
            SandmanEntity.addToRecord(this.getTradingPlayer(), SandmanEntity.RECORD_TRADE);
        }
        if (this.getTradingPlayer() != null && !this.level().isClientSide()) {
            this.characterData().addTrade(this.characterName());
            this.afterTrade(this.getTradingPlayer(), pOffer);
        }
    }

    // XP orbs per trade, like the wandering trader.
    @Override
    protected void rewardTradeXp(MerchantOffer pOffer) {
        if (pOffer.shouldRewardExp()) {
            int xp = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5, this.getZ(), xp));
        }
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double pDistanceToClosestPlayer) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel pLevel, AgeableMob pOtherParent) {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        pCompound.putLong("LastRestockDay", this.lastRestockDay);
        if (this.hasRestriction()) {
            pCompound.putLong("Home", this.getRestrictCenter().asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.lastRestockDay = pCompound.getLong("LastRestockDay");
        if (pCompound.contains("Home")) {
            this.setHome(net.minecraft.core.BlockPos.of(pCompound.getLong("Home")));
        }
    }
}
