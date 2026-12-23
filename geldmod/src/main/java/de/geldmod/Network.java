package de.geldmod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GeldMod.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Print(BlockPos pos, boolean coin, String name, int value, int amount, int[] pixels) {
        void write(FriendlyByteBuf b) {
            b.writeBlockPos(pos);
            b.writeBoolean(coin);
            b.writeUtf(name, Design.MAX_NAME);
            b.writeVarInt(value);
            b.writeVarInt(amount);
            b.writeVarIntArray(pixels);
        }
        static Print read(FriendlyByteBuf b) {
            return new Print(b.readBlockPos(), b.readBoolean(), b.readUtf(Design.MAX_NAME),
                    b.readVarInt(), b.readVarInt(), b.readVarIntArray(512));
        }
    }

    static void register() {
        CHANNEL.registerMessage(0, Print.class, Print::write, Print::read, Network::handle);
    }

    private static void handle(Print msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> print(msg, ctx.get().getSender()));
        ctx.get().setPacketHandled(true);
    }

    /** Alles wird serverseitig geprueft: dem Client wird nicht vertraut. */
    private static void print(Print m, ServerPlayer p) {
        if (p == null || p.isSpectator()) return;
        if (p.distanceToSqr(m.pos.getCenter()) > 64 || !p.level().isLoaded(m.pos)
                || !p.level().getBlockState(m.pos).is(GeldMod.PRESS.get())) return;
        if (GeldMod.OPS_ONLY.get() && !p.hasPermissions(2)) {
            say(p, "Nur Operatoren dürfen Geld drucken.");
            return;
        }
        if (m.pixels.length != Design.width(m.coin) * Design.height(m.coin)
                || m.value < 1 || m.value > Design.MAX_VALUE || m.amount < 1 || m.amount > 64) return;

        Item material = m.coin ? Items.GOLD_NUGGET : Items.PAPER;
        if (!p.isCreative()) {
            if (p.getInventory().countItem(material) < m.amount) {
                say(p, "Dir fehlt Material: " + m.amount + "x " + (m.coin ? "Goldklumpen" : "Papier"));
                return;
            }
            p.getInventory().clearOrCountMatchingItems(s -> s.is(material), m.amount,
                    p.inventoryMenu.getCraftSlots());
        }
        ItemStack out = new ItemStack(m.coin ? GeldMod.COIN.get() : GeldMod.NOTE.get(), m.amount);
        CompoundTag tag = out.getOrCreateTag();
        tag.putString("name", m.name.strip());
        tag.putInt("value", m.value);
        tag.putString("author", p.getGameProfile().getName());
        tag.putIntArray("pixels", m.pixels);
        if (!p.getInventory().add(out)) p.drop(out, false);
        say(p, "Gedruckt!");
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
