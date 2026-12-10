package com.example.razvod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;

public class PhoneScreen extends Screen {
    private enum Page { HOME, CALLS, SHOP, QUESTS, ACH, OFFICE, UPGRADE, SFX, STATS }
    private record App(String name, String icon, Page page) {}

    private static final App[] APPS = {
        new App("Звонок", "app_call", Page.CALLS),
        new App("Магазин", "app_shop", Page.SHOP),
        new App("Задания", "app_tasks", Page.QUESTS),
        new App("Награды", "app_trophy", Page.ACH),
        new App("Офис", "app_office", Page.OFFICE),
        new App("Апгрейд", "app_upgrade", Page.UPGRADE),
        new App("Звуки", "app_sfx", Page.SFX),
        new App("Статистика", "app_stats", Page.STATS)
    };

    private static final int W = 300, H = 260, PER = 5;
    private static final int BLUE = 0xFF3B6BFF, GREEN = 0xFF2EAA55, ORANGE = 0xFFE08A1E,
        RED = 0xFFC83A3A, GRAY = 0xFF4A4F66, PURPLE = 0xFF8A4FD0;

    static Snapshot S = new Snapshot();
    private static String message = "";
    private static int listPage = 0;

    private Page page = Page.HOME;
    private int ticks = 0;

    public PhoneScreen() { super(Text.literal("Телефон")); }

    // ---------- связь с сервером ----------
    static void send(String action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(action);
        ClientPlayNetworking.send(Razvod.ACTION, buf);
    }

    static void apply(Snapshot n) {
        boolean refresh = n.msg.equals("\u0001");
        S = n;
        if (!refresh) message = n.msg;
        if (MinecraftClient.getInstance().currentScreen instanceof PhoneScreen ps) {
            if (n.dialog >= 0 && !refresh) ps.page = Page.CALLS;
            ps.build();
        }
    }

    @Override public void tick() { if (++ticks % 100 == 0) send("refresh"); }
    @Override public boolean shouldPause() { return false; }
    @Override protected void init() { build(); }

    // ---------- рисование ----------
    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static void rrect(DrawContext c, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        for (int k = 0; k < r; k++) {
            double dy = r - k - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x1 + inset, y1 + k, x2 - inset, y1 + k + 1, color);
            c.fill(x1 + inset, y2 - k - 1, x2 - inset, y2 - k, color);
        }
        c.fill(x1, y1 + r, x2, y2 - r, color);
    }

    private static class PButton extends ButtonWidget {
        final int accent;
        PButton(int x, int y, int w, int h, Text t, PressAction a, int accent) {
            super(x, y, w, h, t, a, DEFAULT_NARRATION_SUPPLIER);
            this.accent = accent;
        }

        @Override
        public void renderButton(DrawContext c, int mx, int my, float d) {
            int x = getX(), y = getY();
            int base = active ? accent : 0xFF353846;
            int top = active ? mix(base, 0xFFFFFF, isHovered() ? 0.40f : 0.20f) : mix(base, 0xFFFFFF, 0.05f);
            int bot = mix(base, 0x000000, 0.20f);
            rrect(c, x, y, x + width, y + height, 4, mix(base, 0x000000, 0.55f));
            c.fillGradient(x + 2, y + 2, x + width - 2, y + height - 2, top, bot);
            c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                x + width / 2, y + (height - 8) / 2, active ? 0xFFFFFF : 0x8A8D99);
        }
    }

    private static class TileButton extends ButtonWidget {
        TileButton(int x, int y, int w, int h, PressAction a) {
            super(x, y, w, h, Text.empty(), a, DEFAULT_NARRATION_SUPPLIER);
        }

        @Override
        public void renderButton(DrawContext c, int mx, int my, float d) {
            if (isHovered()) rrect(c, getX(), getY(), getX() + width, getY() + height, 6, 0x50FFFFFF);
        }
    }

    // ---------- построение страниц ----------
    private int L() { return (width - W) / 2; }
    private int T() { return (height - H) / 2; }

    private ButtonWidget btn(int x, int y, int w, String text, ButtonWidget.PressAction a, int accent) {
        ButtonWidget b = new PButton(x, y, w, 20, Text.literal(text), a, accent);
        addDrawableChild(b);
        return b;
    }

    private void go(Page p) { page = p; listPage = 0; message = ""; build(); }

    private void back() { btn(L() + 10, T() + H - 28, W - 20, "Назад в меню", b -> go(Page.HOME), GRAY); }

    private void nav(int y, int total) {
        int x = L() + 10, bw = W - 20;
        int pages = Math.max(1, (total + PER - 1) / PER);
        ButtonWidget prev = btn(x, y, 40, "<", b -> { listPage--; build(); }, GRAY);
        prev.active = listPage > 0;
        btn(x + 44, y, bw - 88, "Меню (" + (listPage + 1) + "/" + pages + ")", b -> go(Page.HOME), GRAY);
        ButtonWidget next = btn(x + bw - 40, y, 40, ">", b -> { listPage++; build(); }, GRAY);
        next.active = listPage < pages - 1;
    }

    private boolean questReady() {
        for (int i = 0; i < 3; i++)
            if (S.qc[i] == 0 && S.qp[i] >= Data.QUESTS[S.q[i]].target()) return true;
        return false;
    }

    private void build() {
        clearChildren();
        int x = L() + 10, bw = W - 20, t = T();

        switch (page) {
            case HOME -> {
                for (int i = 0; i < APPS.length; i++) {
                    App a = APPS[i];
                    int tx = L() + 15 + (i % 4) * 70, ty = t + 86 + (i / 4) * 72;
                    addDrawableChild(new TileButton(tx, ty, 60, 64, b -> go(a.page())));
                }
            }
            case CALLS -> {
                if (S.dialog >= 0 && S.dialog < Data.CLIENTS.length) {
                    for (int i = 0; i < Snapshot.OPTS; i++) {
                        final int n = i;
                        btn(x, t + 128 + i * 21, bw, S.opts[i], b -> send("say:" + n), BLUE);
                    }
                    btn(x, t + 214, bw, "Положить трубку", b -> send("hangup"), RED);
                } else {
                    int from = listPage * PER, to = Math.min(Data.CLIENTS.length, from + PER);
                    for (int i = from; i < to; i++) {
                        final int n = i;
                        Data.Client cl = Data.CLIENTS[i];
                        int row = t + 86 + (i - from) * 24;
                        if (cl.vip() && S.vip == 0) {
                            btn(x, row, bw, "VIP: " + cl.name() + " - открыть за " + Data.VIP_COST, b -> send("vip"), 0xFFB8860B);
                        } else if (cl.vip()) {
                            btn(x, row, bw, "[VIP] Позвонить: " + cl.name(), b -> send("call:" + n), 0xFFD4A017);
                        } else {
                            btn(x, row, bw, "Позвонить: " + cl.name(), b -> send("call:" + n), GREEN);
                        }
                    }
                    nav(t + 86 + PER * 24 + 4, Data.CLIENTS.length);
                }
            }
            case SHOP -> {
                int from = listPage * PER, to = Math.min(Data.SHOP.length, from + PER);
                for (int i = from; i < to; i++) {
                    Data.Product pr = Data.SHOP[i];
                    btn(x + 24, t + 86 + (i - from) * 24, bw - 24, pr.name() + " - " + Data.shopPrice(i, i < S.bought.length ? S.bought[i] : 0) + " монет",
                        b -> send("buy:" + pr.id()), ORANGE);
                }
                nav(t + 86 + PER * 24 + 4, Data.SHOP.length);
            }
            case QUESTS -> {
                for (int i = 0; i < 3; i++) {
                    final int n = i;
                    Data.Quest q = Data.QUESTS[S.q[i]];
                    boolean claimed = S.qc[i] != 0, done = S.qp[i] >= q.target();
                    String label = claimed ? "Получено" : done ? "Забрать +" + q.reward() : "+" + q.reward() + " монет";
                    ButtonWidget b = btn(L() + W - 10 - 90, t + 86 + i * 46 + 14, 90, label, bb -> send("quest:" + n), GREEN);
                    b.active = done && !claimed;
                }
                back();
            }
            case ACH -> {
                nav(t + 86 + PER * 24 + 4, Data.ACHS.length);
            }
            case OFFICE -> {
                for (int i = 0; i < 5; i++) {
                    final int n = i;
                    int lvl = S.office[i];
                    String label = lvl >= Data.OFFICE_MAX
                        ? Data.OFFICE[i].name() + "  ур. " + lvl + "  МАКС"
                        : Data.OFFICE[i].name() + "  ур. " + lvl + "  +" + Data.OFFICE[i].income() + "/мин  -  " + Data.officePrice(i, lvl);
                    ButtonWidget b = btn(x, t + 90 + i * 24, bw, label, bb -> send("office:" + n), PURPLE);
                    b.active = lvl < Data.OFFICE_MAX;
                }
                back();
            }
            case UPGRADE -> {
                boolean max = S.level >= Data.PHONE_COST.length - 1;
                String label = max ? "Максимальный уровень"
                    : "Улучшить до: " + Data.PHONE_NAMES[S.level + 1] + " - " + Data.PHONE_COST[S.level + 1];
                ButtonWidget b = btn(x, t + 170, bw, label, bb -> send("upgrade"), ORANGE);
                b.active = !max;
                back();
            }
            case SFX -> {
                int hw = (bw - 10) / 2;
                for (int i = 0; i < Data.SFX.length; i++) {
                    final int n = i;
                    btn(x + (i % 2) * (hw + 10), t + 140 + (i / 2) * 26, hw, Data.SFX[i], b -> send("sfx:" + n), BLUE);
                }
                back();
            }
            case STATS -> back();
        }
    }

    // ---------- отрисовка ----------
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        TextRenderer tr = textRenderer;
        int x0 = L(), y0 = T();

        // корпус и экран
        rrect(ctx, x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 14, 0xFF3A3F55);
        rrect(ctx, x0, y0, x0 + W, y0 + H, 12, 0xFF0A0B12);
        rrect(ctx, x0 + 5, y0 + 5, x0 + W - 5, y0 + H - 5, 9, 0xFF121A36);
        ctx.fillGradient(x0 + 8, y0 + 8, x0 + W - 8, y0 + H - 8, 0xFF1F2F6E, 0xFF0B1030);
        rrect(ctx, x0 + W / 2 - 22, y0 + 7, x0 + W / 2 + 22, y0 + 14, 3, 0xFF000000);

        // строка состояния
        LocalTime now = LocalTime.now();
        ctx.drawText(tr, String.format("%02d:%02d", now.getHour(), now.getMinute()), x0 + 16, y0 + 8, 0xFFFFFF, false);
        int bx = x0 + W - 36, by = y0 + 8;
        ctx.fill(bx, by, bx + 16, by + 8, 0xFFFFFFFF);
        ctx.fill(bx + 1, by + 1, bx + 15, by + 7, 0xFF111111);
        ctx.fill(bx + 1, by + 1, bx + 14, by + 7, 0xFF3CD070);
        ctx.fill(bx + 16, by + 2, bx + 18, by + 6, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) ctx.fill(bx - 26 + i * 4, by + 8 - (2 + i * 2), bx - 24 + i * 4, by + 8, 0xFFFFFFFF);

        // ранг и деньги
        int rank = Data.rank(S.total);
        String head = "§e" + Data.RANKS[rank] + (S.boost > 0 ? "  §a[x2 ещё " + (S.boost / 20) + " с]" : "");
        ctx.drawCenteredTextWithShadow(tr, Text.literal(head), x0 + W / 2, y0 + 20, 0xFFFFFF);
        rrect(ctx, x0 + 14, y0 + 31, x0 + 24, y0 + 41, 5, 0xFFE0A818);
        rrect(ctx, x0 + 16, y0 + 33, x0 + 22, y0 + 39, 3, 0xFFFFE680);
        ctx.drawText(tr, S.money + " монет", x0 + 28, y0 + 32, 0xFFD24A, true);
        String susp = "Подозрение " + S.susp + "/100";
        ctx.drawText(tr, susp, x0 + W - 14 - tr.getWidth(susp), y0 + 32, 0xFF8C8C, true);
        rrect(ctx, x0 + 14, y0 + 44, x0 + W - 14, y0 + 50, 3, 0xFF05060C);
        int sw = (W - 28) * Math.min(100, S.susp) / 100;
        if (sw > 2) rrect(ctx, x0 + 14, y0 + 44, x0 + 14 + sw, y0 + 50, 3, mix(0xFF3CD070, 0xFFE03030, S.susp / 100f));

        if (!message.isEmpty()) {
            ctx.drawTextWrapped(tr, Text.literal(message), x0 + 14, y0 + 56, W - 28, 0xFFFFFF);
        }

        int cx = x0 + 14, cw = W - 28, ty = y0;

        switch (page) {
            case HOME -> {
                for (int i = 0; i < APPS.length; i++) {
                    int tx = x0 + 15 + (i % 4) * 70, tyy = y0 + 86 + (i / 4) * 72;
                    rrect(ctx, tx, tyy, tx + 60, tyy + 64, 6, 0x30FFFFFF);
                }
            }
            case CALLS -> {
                if (S.dialog >= 0 && S.dialog < Data.CLIENTS.length) {
                    ctx.drawText(tr, "§6" + Data.CLIENTS[S.dialog].name() + " §7| сомнение " + S.doubt + " | §cзасечка " + S.trace, cx, y0 + 78, 0xFFFFFF, true);
                    rrect(ctx, cx, y0 + 88, cx + cw, y0 + 91, 1, 0xFF05060C);
                    int dw = cw * Math.min(100, S.doubt) / 100;
                    if (dw > 2) rrect(ctx, cx, y0 + 88, cx + dw, y0 + 91, 1, mix(0xFFFFC040, 0xFFE03030, S.doubt / 100f));
                    rrect(ctx, cx, y0 + 93, cx + cw, y0 + 96, 1, 0xFF05060C);
                    int tw = cw * Math.min(100, S.trace) / 100;
                    if (tw > 2) rrect(ctx, cx, y0 + 93, cx + tw, y0 + 96, 1, mix(0xFF60A0FF, 0xFFFF2020, S.trace / 100f));
                    ctx.drawTextWrapped(tr, Text.literal("§e" + S.line), cx, y0 + 100, cw, 0xFFFFFF);
                }
            }
            case QUESTS -> {
                ctx.drawText(tr, "Задания дня", cx, y0 + 76, 0xA0C0FF, true);
                for (int i = 0; i < 3; i++) {
                    Data.Quest q = Data.QUESTS[S.q[i]];
                    int ry = y0 + 86 + i * 46;
                    ctx.drawTextWrapped(tr, Text.literal(S.qc[i] != 0 ? "§7" + q.title() : "§f" + q.title()), cx, ry, cw - 100, 0xFFFFFF);
                    rrect(ctx, cx, ry + 24, cx + cw - 100, ry + 30, 3, 0xFF05060C);
                    int pw = (cw - 100) * Math.min(q.target(), S.qp[i]) / q.target();
                    if (pw > 2) rrect(ctx, cx, ry + 24, cx + pw, ry + 30, 3, 0xFF3CD070);
                    ctx.drawText(tr, S.qp[i] + "/" + q.target(), cx, ry + 32, 0xB0B0C0, false);
                }
            }
            case ACH -> {
                int from = listPage * PER, to = Math.min(Data.ACHS.length, from + PER);
                int got = Integer.bitCount(S.ach);
                ctx.drawText(tr, "Награды: " + got + "/" + Data.ACHS.length, cx, y0 + 76, 0xA0C0FF, true);
                for (int i = from; i < to; i++) {
                    Data.Ach a = Data.ACHS[i];
                    boolean has = (S.ach & (1 << i)) != 0;
                    int ry = y0 + 86 + (i - from) * 24;
                    rrect(ctx, cx, ry, cx + cw, ry + 22, 4, has ? 0x40FFC83C : 0x20FFFFFF);
                    ctx.drawText(tr, (has ? "§6[+] " : "§8[ ] ") + (has ? "§e" : "§7") + a.name() + " §8(+" + a.reward() + ")", cx + 4, ry + 3, 0xFFFFFF, false);
                    ctx.drawText(tr, "§7" + a.desc(), cx + 4, ry + 12, 0xFFFFFF, false);
                }
            }
            case OFFICE -> {
                int income = 0;
                for (int i = 0; i < 5; i++) income += Data.OFFICE[i].income() * S.office[i];
                ctx.drawText(tr, "Пассивный доход: " + income + " монет/мин", cx, y0 + 78, 0xA0FFB0, true);
            }
            case UPGRADE -> {
                int lv = S.level;
                int[] cols = {0xFF7A7F8C, 0xFFB5BAC6, 0xFF3B7BFF, 0xFF20222C, 0xFFFFC83C};
                rrect(ctx, x0 + W - 74, y0 + 80, x0 + W - 24, y0 + 150, 7, 0xFF000000);
                rrect(ctx, x0 + W - 72, y0 + 82, x0 + W - 26, y0 + 148, 6, cols[lv]);
                ctx.fillGradient(x0 + W - 68, y0 + 88, x0 + W - 30, y0 + 140, mix(cols[lv], 0xFFFFFF, 0.5f), mix(cols[lv], 0x000000, 0.5f));
                ctx.drawText(tr, "§f" + Data.PHONE_NAMES[lv], cx, y0 + 82, 0xFFFFFF, true);
                ctx.drawText(tr, "Уровень " + lv + "/" + (Data.PHONE_COST.length - 1), cx, y0 + 96, 0xB0B0C0, false);
                ctx.drawText(tr, "§aВыплаты: +" + (lv * 20) + "%", cx, y0 + 112, 0xFFFFFF, false);
                ctx.drawText(tr, "§eСомнение за ошибку: +" + Math.max(15, 35 - 4 * lv), cx, y0 + 126, 0xFFFFFF, false);
                ctx.drawText(tr, "§7Подозрение за ошибку всегда +25", cx, y0 + 140, 0xFFFFFF, false);
            }
            case SFX -> {
                ctx.drawTextWrapped(tr, Text.literal("§7Когда друг в звонке, включи эффект: клиент поверит (сомнение -15). "
                    + "Звук слышат все рядом. Перезарядка 20 секунд."), cx, y0 + 80, cw, 0xFFFFFF);
            }
            case STATS -> {
                String next = rank + 1 < Data.RANKS.length ? " §7(до «" + Data.RANKS[rank + 1] + "»: " + (Data.RANK_AT[rank + 1] - S.total) + ")" : " §6(максимум)";
                String[] lines = {
                    "§eРанг: §f" + Data.RANKS[rank] + next,
                    "§eЗаработано за всё время: §f" + S.total,
                    "§eЗвонков начато: §f" + S.calls,
                    "§eВерных ответов: §f" + S.correct,
                    "§eИдеальных звонков: §f" + S.good,
                    "§eВизитов участкового: §f" + S.cops,
                    "§eПомощь друга эффектами: §f" + S.helps,
                    "§eПокупок в магазине: §f" + S.buys,
                    "§eЗасекали по звонку: §f" + S.traced + "   §eФСБ: §f" + S.fsb,
                    "§eКоманда: §f" + (S.team.isEmpty() ? "нет (играешь один)" : S.team),
                    "§eНаград: §f" + Integer.bitCount(S.ach) + "/" + Data.ACHS.length
                };
                for (int i = 0; i < lines.length; i++) ctx.drawText(tr, lines[i], cx, y0 + 78 + i * 12, 0xFFFFFF, false);
            }
            default -> { }
        }

        super.render(ctx, mouseX, mouseY, delta);

        if (page == Page.HOME) {
            for (int i = 0; i < APPS.length; i++) {
                App a = APPS[i];
                int tx = x0 + 15 + (i % 4) * 70, tyy = y0 + 86 + (i / 4) * 72;
                ctx.drawTexture(new Identifier("razvod", "textures/gui/" + a.icon() + ".png"),
                    tx + 14, tyy + 7, 32, 32, 0f, 0f, 16, 16, 16, 16);
                ctx.drawCenteredTextWithShadow(tr, a.name(), tx + 30, tyy + 47, 0xFFFFFF);
                if (a.page() == Page.QUESTS && questReady()) {
                    rrect(ctx, tx + 44, tyy + 3, tx + 56, tyy + 15, 6, 0xFFE02828);
                    ctx.drawCenteredTextWithShadow(tr, "!", tx + 50, tyy + 5, 0xFFFFFF);
                }
            }
        }
        if (page == Page.SHOP) {
            int from = listPage * PER, to = Math.min(Data.SHOP.length, from + PER);
            for (int i = from; i < to; i++) {
                ItemStack st = new ItemStack(Registries.ITEM.get(new Identifier("razvod", Data.SHOP[i].id())));
                ctx.drawItem(st, x0 + 12, y0 + 86 + (i - from) * 24 + 2);
            }
        }
    }
}
