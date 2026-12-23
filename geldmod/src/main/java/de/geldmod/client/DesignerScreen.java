package de.geldmod.client;

import de.geldmod.Design;
import de.geldmod.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;

public class DesignerScreen extends Screen {
    private static final int CELL = 8;
    private static final int[] PALETTE = {
            0xFF000000, 0xFF555555, 0xFFAAAAAA, 0xFFFFFFFF, 0xFF7A1F1F, 0xFFD93636, 0xFFF28C28, 0xFFF2C12E,
            0xFFFFE066, 0xFFB8860B, 0xFF6B4226, 0xFFD2A679, 0xFF1E5B32, 0xFF3A9D4A, 0xFF5FAF6A, 0xFFB7E4A8,
            0xFF12355B, 0xFF2D6CDF, 0xFF66C7F4, 0xFF1F9E9A, 0xFF4B2A7B, 0xFF9B5DE5, 0xFFF15BB5, 0xFFFFC2D9};
    private enum Tool { STIFT, RADIERER, EIMER, PIPETTE }

    // bleiben erhalten, wenn man das Fenster schliesst
    private static final int[][] drafts = {Templates.create(false), Templates.create(true)};
    private static boolean coin = false;
    private static String name = "Taler";
    private static String value = "10";

    private final BlockPos pos;
    private final Deque<int[]> undo = new ArrayDeque<>();
    private Tool tool = Tool.STIFT;
    private int color = PALETTE[0];
    private boolean mirror = false;
    private String status = "";
    private int left, top;

    private DesignerScreen(BlockPos pos) {
        super(Component.literal("Prägepresse"));
        this.pos = pos;
    }

    public static void open(BlockPos pos) { Minecraft.getInstance().setScreen(new DesignerScreen(pos)); }

    private int[] pixels() { return drafts[coin ? 1 : 0]; }

    @Override
    protected void init() {
        left = (width - 360) / 2;
        top = (height - 204) / 2;
        button(left, top, 70, coin ? "Münze" : "Schein", () -> { coin = !coin; undo.clear(); rebuildWidgets(); });

        EditBox nameBox = new EditBox(font, left + 76, top + 1, 120, 18, Component.literal("Name"));
        nameBox.setMaxLength(Design.MAX_NAME);
        nameBox.setValue(name);
        nameBox.setResponder(s -> name = s);
        addRenderableWidget(nameBox);

        EditBox valueBox = new EditBox(font, left + 202, top + 1, 60, 18, Component.literal("Wert"));
        valueBox.setMaxLength(7);
        valueBox.setFilter(s -> s.matches("\\d*"));
        valueBox.setValue(value);
        valueBox.setResponder(s -> value = s);
        addRenderableWidget(valueBox);

        int bx = left + 270, y = top + 24;
        for (Tool t : Tool.values()) {
            String label = t.name().charAt(0) + t.name().substring(1).toLowerCase();
            button(bx, y, 90, label, () -> { tool = t; status = "Werkzeug: " + label; });
            y += 18;
        }
        button(bx, y, 90, "Spiegeln", () -> { mirror = !mirror; status = "Spiegeln " + (mirror ? "an" : "aus"); });
        button(bx, y + 18, 44, "Zurück", this::undo);
        button(bx + 46, y + 18, 44, "Neu", () -> replace(Templates.create(coin)));
        button(bx, y + 36, 44, "Kopie", this::export);
        button(bx + 46, y + 36, 44, "Laden", this::importCode);
        button(bx, top + 164, 44, "1x", () -> print(1));
        button(bx + 46, top + 164, 44, "16x", () -> print(16));
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 16).build());
    }

    private int canvasX() { return left + (coin ? 64 : 0); }
    private int canvasY() { return top + 24; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int w = Design.width(coin), h = Design.height(coin), cx = canvasX(), cy = canvasY();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!Design.inside(coin, x, y)) continue;
                int c = pixels()[y * w + x];
                if (c == 0) c = (x + y) % 2 == 0 ? 0xFF777777 : 0xFF999999;
                g.fill(cx + x * CELL, cy + y * CELL, cx + (x + 1) * CELL, cy + (y + 1) * CELL, c);
            }
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int x = left + (i % 12) * 16, y = top + 158 + (i / 12) * 16;
            if (PALETTE[i] == color) g.fill(x - 1, y - 1, x + 15, y + 15, 0xFFFFFFFF);
            g.fill(x, y, x + 14, y + 14, PALETTE[i]);
        }
        g.fill(left + 200, top + 158, left + 230, top + 188, color);
        g.drawString(font, status, left, top + 194, 0xFFFFFF);
        super.render(g, mx, my, partial);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        for (int i = 0; i < PALETTE.length; i++) {
            int x = left + (i % 12) * 16, y = top + 158 + (i / 12) * 16;
            if (mx >= x && mx < x + 14 && my >= y && my < y + 14) {
                color = PALETTE[i];
                if (tool == Tool.RADIERER || tool == Tool.PIPETTE) tool = Tool.STIFT;
                return true;
            }
        }
        return paint(mx, my, button, true);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if ((tool == Tool.STIFT || tool == Tool.RADIERER || button == 1) && paint(mx, my, button, false)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    private boolean paint(double mx, double my, int button, boolean start) {
        int x = (int) Math.floor((mx - canvasX()) / CELL), y = (int) Math.floor((my - canvasY()) / CELL);
        if (!Design.inside(coin, x, y)) return false;
        int w = Design.width(coin);
        if (tool == Tool.PIPETTE && button == 0) {
            int picked = pixels()[y * w + x];
            if (picked != 0) { color = picked; tool = Tool.STIFT; }
            return true;
        }
        if (start) remember();
        int c = button == 1 || tool == Tool.RADIERER ? 0 : color;
        if (tool == Tool.EIMER && button == 0) fill(x, y, pixels()[y * w + x], c);
        else set(x, y, c);
        if (mirror && !(tool == Tool.EIMER && button == 0)) set(w - 1 - x, y, c);
        return true;
    }

    private void set(int x, int y, int c) {
        if (Design.inside(coin, x, y)) pixels()[y * Design.width(coin) + x] = c;
    }

    private void fill(int x, int y, int from, int to) {
        if (from == to || !Design.inside(coin, x, y) || pixels()[y * Design.width(coin) + x] != from) return;
        set(x, y, to);
        fill(x + 1, y, from, to);
        fill(x - 1, y, from, to);
        fill(x, y + 1, from, to);
        fill(x, y - 1, from, to);
    }

    private void remember() {
        undo.push(pixels().clone());
        if (undo.size() > 50) undo.removeLast();
    }

    private void undo() {
        if (!undo.isEmpty()) drafts[coin ? 1 : 0] = undo.pop();
    }

    private void replace(int[] next) {
        remember();
        drafts[coin ? 1 : 0] = next;
    }

    private void export() {
        ByteBuffer b = ByteBuffer.allocate(pixels().length * 4);
        for (int c : pixels()) b.putInt(c);
        minecraft.keyboardHandler.setClipboard("GELD:" + Base64.getEncoder().encodeToString(b.array()));
        status = "Design-Code kopiert";
    }

    private void importCode() {
        try {
            String s = minecraft.keyboardHandler.getClipboard().strip();
            if (!s.startsWith("GELD:")) throw new IllegalArgumentException();
            byte[] raw = Base64.getDecoder().decode(s.substring(5));
            if (raw.length != pixels().length * 4) throw new IllegalArgumentException();
            ByteBuffer b = ByteBuffer.wrap(raw);
            int[] next = new int[pixels().length];
            for (int i = 0; i < next.length; i++) next[i] = b.getInt();
            replace(next);
            status = "Design geladen";
        } catch (IllegalArgumentException e) {
            status = "Kein passender Code in der Zwischenablage";
        }
    }

    private void print(int amount) {
        int v = value.isEmpty() ? 0 : Integer.parseInt(value);
        if (v < 1 || v > Design.MAX_VALUE) {
            status = "Wert muss zwischen 1 und " + Design.MAX_VALUE + " liegen";
            return;
        }
        Network.CHANNEL.sendToServer(new Network.Print(pos, coin, name, v, amount, pixels().clone()));
        status = "Druckauftrag gesendet";
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Screen.hasControlDown() && key == 90) { undo(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
