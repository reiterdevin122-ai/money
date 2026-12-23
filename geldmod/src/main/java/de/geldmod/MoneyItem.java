package de.geldmod;

import de.geldmod.client.MoneyRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

public class MoneyItem extends Item {
    public final boolean coin;

    public MoneyItem(boolean coin) {
        super(new Item.Properties());
        this.coin = coin;
    }

    @Override
    public Component getName(ItemStack s) {
        if (s.hasTag() && !s.getTag().getString("name").isEmpty())
            return Component.literal(s.getTag().getString("name"));
        return super.getName(s);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        if (!s.hasTag()) return;
        tip.add(Component.literal("Wert: " + s.getTag().getInt("value")).withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Geprägt von " + s.getTag().getString("author")).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() { return MoneyRenderer.get(); }
        });
    }
}
