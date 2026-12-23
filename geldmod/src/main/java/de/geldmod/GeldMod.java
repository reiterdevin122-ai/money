package de.geldmod;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(GeldMod.ID)
public class GeldMod {
    public static final String ID = "geldmod";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<Block> PRESS = BLOCKS.register("praegepresse",
            () -> new PressBlock(BlockBehaviour.Properties.copy(Blocks.SMITHING_TABLE)));
    public static final RegistryObject<Item> PRESS_ITEM = ITEMS.register("praegepresse",
            () -> new BlockItem(PRESS.get(), new Item.Properties()));
    public static final RegistryObject<Item> NOTE = ITEMS.register("geldschein", () -> new MoneyItem(false));
    public static final RegistryObject<Item> COIN = ITEMS.register("muenze", () -> new MoneyItem(true));

    public static final ForgeConfigSpec CONFIG;
    public static final ForgeConfigSpec.BooleanValue OPS_ONLY;
    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        OPS_ONLY = b.comment("Wenn true, duerfen nur Operatoren Geld drucken (empfohlen fuer Server mit Wirtschaft)")
                .define("nurOperatoren", false);
        CONFIG = b.build();
    }

    public GeldMod() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::creativeTab);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG);
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        Network.register();
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(PRESS_ITEM);
    }

    private void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("geld").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            long sum = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.getItem() instanceof MoneyItem && s.hasTag())
                    sum += (long) s.getTag().getInt("value") * s.getCount();
            }
            long total = sum;
            ctx.getSource().sendSuccess(() -> Component.literal("Du hast " + total + " bei dir."), false);
            return 1;
        }));
    }
}
