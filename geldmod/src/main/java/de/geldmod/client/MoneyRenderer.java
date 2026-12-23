package de.geldmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.geldmod.Design;
import de.geldmod.MoneyItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Zeichnet die selbst gemalten Pixel direkt auf das Item. */
public class MoneyRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation WHITE = new ResourceLocation("geldmod", "textures/white.png");
    private static MoneyRenderer instance;

    private MoneyRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static MoneyRenderer get() {
        if (instance == null) instance = new MoneyRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        boolean coin = ((MoneyItem) stack.getItem()).coin;
        int w = Design.width(coin), h = Design.height(coin);
        int[] px = stack.hasTag() ? stack.getTag().getIntArray("pixels") : new int[0];
        if (px.length != w * h) px = Templates.create(coin);

        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        float size = 1f / w;
        float top = 0.5f + h * size / 2f;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                if ((c >>> 24) == 0 || !Design.inside(coin, x, y)) continue;
                float x0 = x * size, y1 = top - y * size;
                vertex(out, pose, x0, y1 - size, c, light, overlay);
                vertex(out, pose, x0 + size, y1 - size, c, light, overlay);
                vertex(out, pose, x0 + size, y1, c, light, overlay);
                vertex(out, pose, x0, y1, c, light, overlay);
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, int c, int light, int overlay) {
        out.vertex(pose.last().pose(), x, y, 0.5f)
                .color((c >> 16) & 255, (c >> 8) & 255, c & 255, 255)
                .uv(0.5f, 0.5f).overlayCoords(overlay).uv2(light)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
