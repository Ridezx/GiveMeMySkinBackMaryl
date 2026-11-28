package net.ridez.horror.item.custom;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.ridez.horror.network.ModNetwork;
import net.ridez.horror.quest.EndingPoints;

import java.util.function.Consumer;

// The Crank: the mod's jack-in-the-box, held in the right hand (its own 3D model, client/CrankItemRenderer). Used, the
// left hand comes across and winds it (client/CrankScreen: the player turns a handle on the screen, the tune plays)
// until the jack pops, happy or evil by the player's ending points; in Avolition, by the throne's own box, the evil one
// starts the bad ending (dimension/AvolitionFinale).
public class CrankItem extends Item {
    public CrankItem(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pHand) {
        ItemStack stack = pPlayer.getItemInHand(pHand);
        if (pHand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (pPlayer instanceof ServerPlayer player) {
            ModNetwork.sendToPlayer(player, new ModNetwork.OpenCrank(EndingPoints.good(player)));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> pConsumer) {
        pConsumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return net.ridez.horror.client.CrankItemRenderer.get();
            }

            // Its own hold in first person: lower and in towards the middle of the screen (so the box and its crank
            // are in view), raised as it's taken out.
            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack pPose, net.minecraft.client.player.LocalPlayer pPlayer,
                                                   net.minecraft.world.entity.HumanoidArm pArm, ItemStack pStack, float pPartialTick,
                                                   float pEquip, float pSwing) {
                int side = pArm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
                pPose.translate(side * 0.16F, -0.16F - pEquip * 0.6F, -0.62F);
                return true;
            }
        });
    }
}
