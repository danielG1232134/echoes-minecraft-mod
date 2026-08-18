package dev.echoes;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public final class EchoesMod implements ModInitializer {
    public static final String MOD_ID = "echoes";

    public static final ResourceKey<ConfiguredFeature<?, ?>> ECHO_TREE_FEATURE =
        ResourceKey.create(Registries.CONFIGURED_FEATURE, id("echo_tree"));
    public static final ResourceKey<ConfiguredFeature<?, ?>> ECHO_TREE_TALL_FEATURE =
        ResourceKey.create(Registries.CONFIGURED_FEATURE, id("echo_tree_tall"));
    public static final TreeGrower ECHO_TREE_GROWER = new TreeGrower(
        "echoes_echo_tree", 0.5f, Optional.empty(), Optional.empty(),
        Optional.of(ECHO_TREE_FEATURE), Optional.of(ECHO_TREE_TALL_FEATURE),
        Optional.empty(), Optional.empty());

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

    public static final Item DISTORTION_HOURGLASS = Registry.register(
        BuiltInRegistries.ITEM, id("distortion_hourglass"),
        new DistortionHourglassItem(new Item.Properties().stacksTo(1).durability(96)));

    public static final Block ECHO_LEAVES = Registry.register(
        BuiltInRegistries.BLOCK, id("echo_leaves"),
        new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AZALEA_LEAVES)
            .strength(0.25f).sound(SoundType.AZALEA_LEAVES).lightLevel(state -> 3).noOcclusion()));

    public static final Item ECHO_LEAVES_ITEM = Registry.register(
        BuiltInRegistries.ITEM, id("echo_leaves"),
        new BlockItem(ECHO_LEAVES, new Item.Properties()));

    public static final Map<String, Block> CHRONO_BEACONS = registerChronoBeacons();
    public static final Block CHRONO_BEACON = CHRONO_BEACONS.get("white");
    public static final Item CHRONO_BEACON_ITEM =
        BuiltInRegistries.ITEM.get(id("chrono_beacon"));

    public static final Block TEMPORAL_SOIL = registerBlock("temporal_soil",
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK)
            .strength(0.7f).sound(SoundType.GRASS).lightLevel(state -> 3)));

    public static final Block ECHO_LOG = registerBlock("echo_log",
        new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)
            .strength(2.2f).sound(SoundType.WOOD)));

    public static final Block ECHO_PLANKS = registerBlock("echo_planks",
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
            .strength(2.0f, 3.0f).sound(SoundType.WOOD)));

    public static final Block ECHO_SAPLING = registerBlock("echo_sapling",
        new TemporalSaplingBlock(ECHO_TREE_GROWER,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)
                .lightLevel(state -> 4).noOcclusion()));

    public static final Block ECHO_GRASS = registerBlock("echo_grass",
        new TemporalGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)
            .lightLevel(state -> 6).noOcclusion()));

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
            .register(entries -> entries.accept(ECHO_SHARD));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(entries -> {
                entries.accept(TIME_SPINDLE);
                entries.accept(DISTORTION_HOURGLASS);
            });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(entries -> {
                entries.accept(RESONANT_STONE_ITEM);
                entries.accept(CHRONO_BEACON_ITEM);
            });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS)
            .register(entries -> {
                entries.accept(ECHO_LEAVES_ITEM);
                entries.accept(TEMPORAL_SOIL);
                entries.accept(ECHO_LOG);
                entries.accept(ECHO_SAPLING);
                entries.accept(ECHO_GRASS);
            });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS)
            .register(entries -> entries.accept(ECHO_PLANKS));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TimeMemory.tick(server);
            PlayerTimeHistory.tick(server);
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Block registerBlock(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block, new Item.Properties()));
        return block;
    }

    private static Map<String, Block> registerChronoBeacons() {
        Map<String, Integer> colors = new LinkedHashMap<>();
        colors.put("white", 0xF9FFFF);
        colors.put("orange", 0xF9801D);
        colors.put("magenta", 0xC74EBD);
        colors.put("light_blue", 0x3AB3DA);
        colors.put("yellow", 0xFED83D);
        colors.put("lime", 0x80C71F);
        colors.put("pink", 0xF38BAA);
        colors.put("gray", 0x474F52);
        colors.put("light_gray", 0x9D9D97);
        colors.put("cyan", 0x169C9C);
        colors.put("purple", 0x8932B8);
        colors.put("blue", 0x3C44AA);
        colors.put("brown", 0x835432);
        colors.put("green", 0x5E7C16);
        colors.put("red", 0xB02E26);
        colors.put("black", 0x1D1D21);
        Map<String, Block> blocks = new LinkedHashMap<>();
        colors.forEach((color, rgb) -> {
            String name = color.equals("white") ? "chrono_beacon" : color + "_chrono_beacon";
            Block block = Registry.register(BuiltInRegistries.BLOCK, id(name),
                new ChronoBeaconBlock(BlockBehaviour.Properties.of()
                    .strength(4.5f, 8.0f).sound(SoundType.METAL).lightLevel(state -> 12), rgb));
            Registry.register(BuiltInRegistries.ITEM, id(name),
                new BlockItem(block, new Item.Properties()));
            blocks.put(color, block);
        });
        return Map.copyOf(blocks);
    }
}
