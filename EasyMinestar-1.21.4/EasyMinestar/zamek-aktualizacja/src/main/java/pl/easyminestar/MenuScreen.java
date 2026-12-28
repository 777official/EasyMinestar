package pl.easyminestar;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class MenuScreen extends Screen {
    private static final int W = 130, H = 18;
    private static final String[] COLOR_NAMES = {"Zielony", "Niebieski", "Czerwony"};
    private static final int[] COLORS = {0xFF2E9E4F, 0xFF2F6FD0, 0xFFC0392B};

    private final boolean[] open = new boolean[2];
    private boolean dragging;
    private int slider = -1;
    private double grabX, grabY;
    private float drawX = Config.data.x, drawY = Config.data.y;
    private long last = Util.getMeasuringTimeMs();

    public MenuScreen() {
        super(Text.literal("EasyMinestar"));
    }

    private Config.Option option(int i) {
        return i == 0 ? Config.data.first : Config.data.test;
    }

    private int height(int i) {
        return open[i] ? H * 4 : H;
    }

    private int totalHeight() {
        return H * 3 + height(0) + height(1);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, this.height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Config c = Config.data;
        // trzymaj menu w granicach ekranu
        c.x = Math.max(0, Math.min(c.x, width - W));
        c.y = Math.max(0, Math.min(c.y, this.height - totalHeight()));
        long now = Util.getMeasuringTimeMs();
        float t = 1f - (float) Math.exp(-(now - last) / 40.0); // płynny ruch
        last = now;
        drawX += (c.x - drawX) * t;
        drawY += (c.y - drawY) * t;

        int x = Math.round(drawX), y = Math.round(drawY);
        row(ctx, x, y, 0xFF8E44AD, "Subskrybuj");
        y += H;
        for (int i = 0; i < 2; i++) {
            Config.Option o = option(i);
            row(ctx, x, y, o.enabled ? COLORS[Math.floorMod(o.color, 3)] : 0xFF2B2B2B,
                    (i == 0 ? "123" : "Test") + (o.enabled ? "  [ON]" : "  [OFF]"));
            y += H;
            if (!open[i]) continue;
            row(ctx, x, y, 0xFF1A1A1A, "  Powiadomienia: " + (o.notify ? "tak" : "nie"));
            y += H;
            row(ctx, x, y, 0xFF1A1A1A, "  Kolor: " + COLOR_NAMES[Math.floorMod(o.color, 3)]);
            y += H;
            ctx.fill(x, y, x + W, y + H, 0xFF1A1A1A);
            ctx.fill(x, y, x + W * o.power / 100, y + H, 0xFF555555);
            ctx.drawTextWithShadow(textRenderer, "  Moc: " + o.power + "%", x + 4, y + 5, 0xFFFFFF);
            y += H;
        }
        row(ctx, x, y, 0xFFB8860B, "Zrób eventówkę");
        row(ctx, x, y + H, 0xFF9C7A3C, "Zrób Zamek z Piasku");
    }

    private void makeEventItem(boolean castle) {
        MinecraftClient mc = MinecraftClient.getInstance();
        MinecraftServer server = mc.getServer(); // tylko Twój świat / LAN, który hostujesz
        if (mc.player == null) return;
        if (server == null) {
            mc.player.sendMessage(Text.literal("Działa tylko w Twoim świecie"), true);
            return;
        }
        UUID id = mc.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player == null) return;
            ItemStack stack = player.getMainHandStack();
            if (stack.isEmpty()) {
                player.sendMessage(Text.literal("Weź item do ręki"), true);
                return;
            }
            stack.set(DataComponentTypes.CUSTOM_NAME,
                    Text.literal(castle ? "Zamek z Piasku" : "Eventówka").formatted(Formatting.GOLD, Formatting.BOLD));
            stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                    Text.literal(castle ? "PPM: buduje zamek na 10 s" : "Przedmiot eventowy").formatted(Formatting.LIGHT_PURPLE))));
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            if (castle) stack.set(DataComponentTypes.ITEM_MODEL, Zamek.MODEL);
            else stack.set(DataComponentTypes.ITEM_MODEL,
                    stack.getItem().getComponents().get(DataComponentTypes.ITEM_MODEL));
            player.sendMessage(Text.literal("Gotowe!"), true);
        });
        close();
    }

    private void row(DrawContext ctx, int x, int y, int bg, String text) {
        ctx.fill(x, y, x + W, y + H, bg);
        ctx.drawTextWithShadow(textRenderer, text, x + 4, y + 5, 0xFFFFFF);
    }

    private void setPower(double mouseX) {
        int p = (int) Math.round((mouseX - Config.data.x) * 100 / W);
        option(slider).power = Math.max(0, Math.min(100, p));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Config c = Config.data;
        if (mx < c.x || mx >= c.x + W || my < c.y) return false;
        int y = c.y;
        if (my < y + H) {
            if (button == 0) {
                dragging = true;
                grabX = mx - c.x;
                grabY = my - c.y;
            }
            return true;
        }
        y += H;
        for (int i = 0; i < 2; i++) {
            if (my < y + height(i)) {
                int line = (int) (my - y) / H;
                Config.Option o = option(i);
                if (line == 0 && button == 0) o.enabled = !o.enabled;
                else if (line == 0 && button == 1) open[i] = !open[i];
                else if (line == 1 && button == 0) o.notify = !o.notify;
                else if (line == 2 && button == 0) o.color = (o.color + 1) % 3;
                else if (line == 3 && button == 0) {
                    slider = i;
                    setPower(mx);
                }
                return true;
            }
            y += height(i);
        }
        if (my < y + H && button == 0) {
            makeEventItem(false);
            return true;
        }
        if (my >= y + H && my < y + H * 2 && button == 0) {
            makeEventItem(true);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            Config.data.x = (int) (mx - grabX);
            Config.data.y = (int) (my - grabY);
            return true;
        }
        if (slider >= 0) {
            setPower(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        slider = -1;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (EasyMinestar.menuKey.matchesKey(key, scan)) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
