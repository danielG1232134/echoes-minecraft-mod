package dev.echoes;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class EchoesMod implements ModInitializer {
    public static final String MOD_ID = "echoes";

    public static final Item ECHO_SHARD = Registry.register(
        BuiltInRegistries.ITEM, id("echo_shard"), new Item(new Item.Properties()));

    public static final TimeSpindleItem TIME_SPINDLE = Registry.register(
        BuiltInRegistries.ITEM, id("time_spindle"),
        new TimeSpindleItem(new Item.Properties().stacksTo(1).durability(64)));

    public static final Block RESONANT_STONE = Registry.register(
        BuiltInRegistries.BLOCK, id("resonant_stone"),
        new ResonantStoneBlock(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f).sound(SoundType.AMETHYST).lightLevel(state -> 7)));

    public static final Item RESONANT_STONE_ITEM = Registry.register(
        BuiltInRegistries.ITEM, id("resonant_stone"),
        new BlockItem(RESONANT_STONE, new Item.Properties()));

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
            .register(entries -> entries.accept(ECHO_SHARD));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(entries -> entries.accept(TIME_SPINDLE));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(entries -> entries.accept(RESONANT_STONE_ITEM));
        ServerTickEvents.END_SERVER_TICK.register(TimeMemory::tick);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
