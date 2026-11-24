package net.ridez.horror.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.ridez.horror.HorrorMod;

import java.util.List;

// The Meteorite Pickaxe (King's level 3 trade): it mines only the asteroids' blocks (the horrormod:meteorite block tag:
// Deadrock Ore and the asteroids' dark rock), at an iron pickaxe's speed, and gets their drops; anything else it
// breaks no better than a bare hand. It's the one tool that can break anything in the Torture dimension (and there,
// only those blocks; see TortureRules). Its name is unreadable: always shown scrambled.
public class MeteoritePickaxeItem extends Item {
    public static final TagKey<Block> METEORITE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "meteorite"));

    public MeteoritePickaxeItem(Properties pProperties) {
        super(pProperties.durability(250).component(DataComponents.TOOL, new Tool(List.of(Tool.Rule.minesAndDrops(METEORITE, 6.0F)), 1.0F, 1)));
    }

    @Override
    public Component getName(ItemStack pStack) {
        return super.getName(pStack).copy().withStyle(ChatFormatting.OBFUSCATED);
    }
}
