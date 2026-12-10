package com.example.razvod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class Razvod implements ModInitializer {
    public static final Identifier ACTION = new Identifier("razvod", "action");
    public static final Identifier STATE = new Identifier("razvod", "state");

    public static final Item PHONE = new PhoneItem(new Item.Settings().maxCount(1));
    public static final Item GOD_PICKAXE = new GodPickaxe(new Item.Settings().fireproof());

    /** Все предметы мода: id -> предмет. Порядок важен для творческой вкладки. */
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    static {
        ITEMS.put("phone", PHONE);
        ITEMS.put("god_pickaxe", GOD_PICKAXE);
        ITEMS.put("god_shovel", new Gadgets.GodShovel(new Item.Settings().fireproof()));
        ITEMS.put("god_axe", new Gadgets.GodAxe(new Item.Settings().fireproof()));
        ITEMS.put("sausage_sword", new Gadgets.SausageSword(new Item.Settings().fireproof()));
        ITEMS.put("banhammer", new Gadgets.Banhammer(new Item.Settings().maxCount(1)));
        ITEMS.put("pig_bow", Gadgets.PIG_BOW);
        ITEMS.put("thunder_staff", Gadgets.THUNDER_STAFF);
        ITEMS.put("bucket_jetpack", Gadgets.BUCKET_JETPACK);
        ITEMS.put("trampoline", Gadgets.TRAMPOLINE);
        ITEMS.put("invis_hat", Gadgets.INVIS_HAT);
        ITEMS.put("speed_slippers", Gadgets.SPEED_SLIPPERS);
        ITEMS.put("chicken_parachute", Gadgets.CHICKEN_PARACHUTE);
        ITEMS.put("battle_whistle", Gadgets.BATTLE_WHISTLE);
        ITEMS.put("magnet", Gadgets.MAGNET);
        ITEMS.put("melon_launcher", Gadgets.MELON_LAUNCHER);
        ITEMS.put("dynamite_rod", Gadgets.DYNAMITE_ROD);
        ITEMS.put("giant_glove", new Gadgets.Glove(new Item.Settings().maxCount(1)));
        ITEMS.put("shrink_ray", new Gadgets.ShrinkRay(new Item.Settings().maxCount(1)));
        ITEMS.put("night_goggles", Gadgets.NIGHT_GOGGLES);
        ITEMS.put("spring_boots", Gadgets.SPRING_BOOTS);
        ITEMS.put("flippers", Gadgets.FLIPPERS);
        ITEMS.put("luck_cube", Gadgets.LUCK_CUBE);
        ITEMS.put("grandma_pie", new Item(new Item.Settings().food(new FoodComponent.Builder()
            .hunger(8).saturationModifier(1.2f).alwaysEdible()
            .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1), 1.0f).build())));
        ITEMS.put("grapple_hook", Gadgets.GRAPPLE_HOOK);
        ITEMS.put("fire_wand", Gadgets.FIRE_WAND);
        ITEMS.put("ice_staff", Gadgets.ICE_STAFF);
        ITEMS.put("ender_donut", Gadgets.ENDER_DONUT);
        ITEMS.put("megaphone", Gadgets.MEGAPHONE);
        ITEMS.put("extinguisher", Gadgets.EXTINGUISHER);
        ITEMS.put("popper", Gadgets.POPPER);
    }

    public static final EntityType<CopEntity> COP = EntityType.Builder
        .create(CopEntity::new, SpawnGroup.MISC).setDimensions(0.6f, 1.95f).maxTrackingRange(10).build("cop");
    public static final EntityType<AgentEntity> AGENT = EntityType.Builder
        .create(AgentEntity::new, SpawnGroup.MISC).setDimensions(0.6f, 1.95f).maxTrackingRange(10).build("agent");
    public static final EntityType<CombatChicken> COMBAT_CHICKEN = EntityType.Builder
        .create(CombatChicken::new, SpawnGroup.CREATURE).setDimensions(0.4f, 0.7f).maxTrackingRange(8).build("combat_chicken");
    public static final EntityType<ProjectilePig> PROJECTILE_PIG = EntityType.Builder
        .create(ProjectilePig::new, SpawnGroup.CREATURE).setDimensions(0.9f, 0.9f).maxTrackingRange(8).build("projectile_pig");

    /** Задаётся на клиенте: открывает экран телефона. */
    public static Runnable openScreen = null;

    private static final Random RND = new Random();
    private static final int DOUBT_ON_RIGHT = 6;
    private static final int PAY_DIVIDER = 8;               // верный ответ платит pay / 8
    private static final int SUSPICION_ON_MISTAKE = 25;     // шкала подозрения не меняется
    private static final int TRACE_ON_MISTAKE = 15;
    private static final int FSB_CHANCE = 7;                // процентов
    private static final int SFX_COOLDOWN = 400;

    private static class Call {
        final int client;
        int round = 0, mistakes = 0, correct = 0, doubt = 0, trace = 0, sec = 0, right = 0;
        int[] scenes;
        String line = "";
        final String[] opts = new String[Snapshot.OPTS];
        Call(int client) { this.client = client; }
    }

    private static final Map<UUID, Call> CALLS = new HashMap<>();
    private static final Map<UUID, Integer> SFX_LAST = new HashMap<>();

    // ---------- тюрьма ----------
    private record Jail(ServerWorld world, double x, double y, double z, float yaw, float pitch, int release) {}
    private static final Map<UUID, Jail> JAIL = new HashMap<>();
    private static final Map<UUID, Integer> ARREST = new HashMap<>();   // кого заберут и когда
    private static final int JAIL_TICKS = 800;

    private static BlockPos jailCenter(MinecraftServer server) {
        BlockPos sp = server.getOverworld().getSpawnPos();
        return new BlockPos(sp.getX(), 300, sp.getZ());
    }

    private static void buildJail(ServerWorld world, BlockPos c) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int dy = -1; dy <= 3; dy++) {
                    boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2 || dy == -1 || dy == 3;
                    world.setBlockState(c.add(dx, dy, dz), wall ? Blocks.STONE_BRICKS.getDefaultState() : Blocks.AIR.getDefaultState());
                }
        world.setBlockState(c.add(0, 3, 0), Blocks.SEA_LANTERN.getDefaultState());
        for (int dy = 1; dy <= 2; dy++) world.setBlockState(c.add(2, dy, 0), Blocks.IRON_BARS.getDefaultState());
    }

    private static void arrest(ServerPlayerEntity p, MinecraftServer server) {
        if (JAIL.containsKey(p.getUuid())) return;
        ServerWorld over = server.getOverworld();
        BlockPos c = jailCenter(server);
        buildJail(over, c);
        JAIL.put(p.getUuid(), new Jail(p.getServerWorld(), p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch(),
            server.getTicks() + JAIL_TICKS));
        CALLS.remove(p.getUuid());
        for (AgentEntity a : p.getServerWorld().getEntitiesByClass(AgentEntity.class, p.getBoundingBox().expand(24), x -> true)) a.discard();
        p.teleport(over, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0f, 0f);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, JAIL_TICKS, 4));
        p.sendMessage(Text.literal("§5Вас увезли в тюрьму ФСБ. Сидеть " + (JAIL_TICKS / 20) + " секунд."));
    }

    private static void release(ServerPlayerEntity p, Jail j) {
        p.removeStatusEffect(StatusEffects.MINING_FATIGUE);
        p.teleport(j.world(), j.x(), j.y(), j.z(), j.yaw(), j.pitch());
        p.sendMessage(Text.literal("§aВас выпустили. Больше так не делайте."));
    }

    @Override
    public void onInitialize() {
        ITEMS.forEach((id, item) -> Registry.register(Registries.ITEM, new Identifier("razvod", id), item));
        Registry.register(Registries.ENTITY_TYPE, new Identifier("razvod", "cop"), COP);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("razvod", "agent"), AGENT);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("razvod", "combat_chicken"), COMBAT_CHICKEN);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("razvod", "projectile_pig"), PROJECTILE_PIG);
        FabricDefaultAttributeRegistry.register(COP, IronGolemEntity.createIronGolemAttributes()
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 50.0));
        FabricDefaultAttributeRegistry.register(AGENT, IronGolemEntity.createIronGolemAttributes()
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9.0)
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 70.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32));
        FabricDefaultAttributeRegistry.register(COMBAT_CHICKEN, ChickenEntity.createChickenAttributes()
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35));
        FabricDefaultAttributeRegistry.register(PROJECTILE_PIG, PigEntity.createPigAttributes());
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> ITEMS.values().forEach(e::add));

        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            String action = buf.readString(64);
            server.execute(() -> handle(player, action));
        });

        // игрок вышел: чистим его данные, чтобы на сервере ничего не копилось
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            CALLS.remove(id);
            SFX_LAST.remove(id);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            Jail j = JAIL.get(p.getUuid());
            if (j != null) {
                if (server.getTicks() >= j.release()) { JAIL.remove(p.getUuid()); release(p, j); }
                return;
            }
            BlockPos c = jailCenter(server);
            if (p.getY() > 290 && Math.abs(p.getX() - c.getX()) < 8 && Math.abs(p.getZ() - c.getZ()) < 8) {
                BlockPos sp = server.getOverworld().getSpawnPos();
                int y = server.getOverworld().getTopY(Heightmap.Type.MOTION_BLOCKING, sp.getX(), sp.getZ());
                p.removeStatusEffect(StatusEffects.MINING_FATIGUE);
                p.teleport(server.getOverworld(), sp.getX() + 0.5, y, sp.getZ() + 0.5, 0f, 0f);
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("razvod")
            .then(literal("team")
                .then(literal("join").then(argument("name", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    String name = StringArgumentType.getString(ctx, "name").toLowerCase(Locale.ROOT);
                    if (name.length() > 16) name = name.substring(0, 16);
                    setTeam(p, name);
                    return 1;
                })))
                .then(literal("leave").executes(ctx -> {
                    setTeam(ctx.getSource().getPlayerOrThrow(), null);
                    return 1;
                }))
                .then(literal("info").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    MinecraftServer server = p.getServer();
                    WalletStore st = WalletStore.of(server);
                    String team = st.teamName(p.getUuid());
                    StringBuilder sb = new StringBuilder();
                    for (ServerPlayerEntity m : members(server, st, st.keyOf(p.getUuid()))) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(m.getName().getString());
                    }
                    String text = (team.isEmpty() ? "Ты играешь один. " : "Команда «" + team + "». ") + "Сейчас онлайн: " + sb;
                    ctx.getSource().sendFeedback(() -> Text.literal(text), false);
                    return 1;
                })))));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int t = server.getTicks();
            if (t % 10 == 0) keepPhones(server);
            if (t % 20 == 0 && !server.getPlayerManager().getPlayerList().isEmpty()) slowTick(server);
        });
    }

    // ---------- команды ----------
    private static void setTeam(ServerPlayerEntity p, String name) {
        MinecraftServer server = p.getServer();
        WalletStore st = WalletStore.of(server);
        if (name == null) st.teams.remove(p.getUuid()); else st.teams.put(p.getUuid(), name);
        st.markDirty();
        Wallet w = st.of(p.getUuid());
        String msg = name == null ? "§7Ты вышел из команды и снова играешь один."
            : "§aТы в команде «" + name + "». Деньги, задания и офис теперь общие с теми, кто вступил в неё.";
        p.sendMessage(Text.literal(msg));
        CALLS.remove(p.getUuid());
        sync(p, st, w, msg);
    }

    private static List<ServerPlayerEntity> members(MinecraftServer server, WalletStore st, String key) {
        List<ServerPlayerEntity> list = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
            if (st.keyOf(p.getUuid()).equals(key)) list.add(p);
        return list;
    }

    private static void tell(List<ServerPlayerEntity> to, String text) {
        for (ServerPlayerEntity p : to) p.sendMessage(Text.literal(text));
    }

    // ---------- телефон у каждого (дёшево: только вокруг игроков) ----------
    private static boolean hasPhone(ServerPlayerEntity p) {
        return p.getInventory().contains(new ItemStack(PHONE))
            || p.currentScreenHandler.getCursorStack().isOf(PHONE);
    }

    private static void keepPhones(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive()) continue;
            for (ItemEntity e : p.getServerWorld().getEntitiesByClass(ItemEntity.class,
                    p.getBoundingBox().expand(8), i -> i.getStack().isOf(PHONE))) e.discard();
            if (!hasPhone(p)) p.getInventory().insertStack(new ItemStack(PHONE));
        }
    }

    // ---------- раз в секунду: офис, удвоение, события, засечка ----------
    private static void slowTick(MinecraftServer server) {
        WalletStore st = WalletStore.of(server);
        long day = server.getOverworld().getTimeOfDay() / 24000L;
        Map<String, List<ServerPlayerEntity>> groups = new HashMap<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
            groups.computeIfAbsent(st.keyOf(p.getUuid()), k -> new ArrayList<>()).add(p);

        for (Map.Entry<String, List<ServerPlayerEntity>> g : groups.entrySet()) {
            Wallet w = st.wallet(g.getKey());
            List<ServerPlayerEntity> mem = g.getValue();
            Progress.rollQuests(w, day);
            if (w.boost > 0) w.boost = Math.max(0, w.boost - 20);
            int perMinute = 0;
            for (int i = 0; i < 5; i++) perMinute += Data.OFFICE[i].income() * w.office[i];
            if (perMinute > 0) {
                w.frac += perMinute / 60.0;
                int add = (int) w.frac;
                if (add > 0) { w.frac -= add; w.money += add; w.total += add; }
            }
            w.eventTimer -= 20;
            if (w.eventTimer <= 0) {
                w.eventTimer = 6000 + RND.nextInt(6000);
                randomEvent(w, mem);
            }
            announce(w, mem);
            w.markDirty();
        }

        for (Iterator<Map.Entry<UUID, Integer>> it = ARREST.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            if (server.getTicks() < e.getValue()) continue;
            it.remove();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p != null) arrest(p, server);
        }
        for (Iterator<Map.Entry<UUID, Jail>> it = JAIL.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Jail> e = it.next();
            if (server.getTicks() < e.getValue().release()) continue;
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null) continue;   // выпустим, когда зайдёт
            it.remove();
            release(p, e.getValue());
        }

        // звонки идут: засечка растёт со временем
        for (Iterator<Map.Entry<UUID, Call>> it = CALLS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Call> e = it.next();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null) { it.remove(); continue; }
            Call c = e.getValue();
            c.sec++;
            if (c.sec % (Data.CLIENTS[c.client].vip() ? 2 : 3) == 0) c.trace++;
            if (c.trace >= 100) {
                it.remove();
                Wallet w = st.of(p.getUuid());
                String m = traced(p, w);
                w.markDirty();
                sync(p, st, w, m);
            }
        }
    }

    private static void randomEvent(Wallet w, List<ServerPlayerEntity> mem) {
        switch (RND.nextInt(4)) {
            case 0 -> {
                int x = 100 + RND.nextInt(101);
                w.money += x; w.total += x;
                tell(mem, "§6Денежный дождь! В кошелёк упало " + x + " монет.");
            }
            case 1 -> {
                w.money += 30;
                w.suspicion = Math.max(0, w.suspicion - 15);
                tell(mem, "§dЗвонит бабушка: «Держите пирожки!» +30 монет, подозрение -15.");
            }
            case 2 -> {
                w.suspicion = Math.min(95, w.suspicion + 15);
                tell(mem, "§cНалоговая проверка! Подозрение выросло на 15.");
            }
            default -> {
                w.boost = 6000;
                tell(mem, "§aУдачный час! Все выплаты x2 на 5 минут.");
            }
        }
    }

    private static void announce(Wallet w, List<ServerPlayerEntity> mem) {
        for (String s : Progress.checkAchievements(w)) tell(mem, s);
    }

    // ---------- вспомогательное ----------
    private static int num(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return -1; }
    }

    private static int earn(Wallet w, int base) {
        double mul = 1 + 0.2 * w.phoneLevel;
        if (w.boost > 0) mul *= 2;
        int amt = Math.max(1, (int) Math.round(base * mul));
        w.money += amt;
        w.total += amt;
        Progress.quest(w, Data.Q_EARN, amt);
        return amt;
    }

    private static String garble(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(Character.isLetter(ch) && RND.nextInt(100) < 22 ? '#' : ch);
        return b.toString();
    }

    /** Готовит следующую реплику и 4 варианта. Возвращает true, если связь плохая. */
    private static boolean prepare(Call c) {
        String[][] sc = Data.CLIENTS[c.client].scenes();
        int s = c.scenes[c.round];
        String right = sc[s][1];
        int o1, o2;
        do { o1 = RND.nextInt(sc.length); } while (o1 == s);
        do { o2 = RND.nextInt(sc.length); } while (o2 == s || o2 == o1);
        List<String> list = new ArrayList<>();
        list.add(right);
        list.add(sc[o1][1]);
        list.add(sc[o2][1]);
        list.add(Data.BAD[RND.nextInt(Data.BAD.length)]);
        Collections.shuffle(list, RND);
        for (int i = 0; i < Snapshot.OPTS; i++) c.opts[i] = list.get(i);
        c.right = list.indexOf(right);
        boolean bad = RND.nextInt(100) < 15;
        c.line = bad ? garble(sc[s][0]) : sc[s][0];
        return bad;
    }

    private static void endCall(Wallet w, Call c) {
        if (c.mistakes == 0 && c.correct >= 8) w.good++;
    }

    /** Звонок засекли: клиент выяснил координаты и вызвал власти. */
    private static String traced(ServerPlayerEntity p, Wallet w) {
        w.traced++;
        String xyz = (int) p.getX() + " " + (int) p.getY() + " " + (int) p.getZ();
        return "§4Звонок засекли! Координаты (" + xyz + ") ушли властям. " + summonLaw(p, w, true);
    }

    /** Вызывает участкового (или, редко, ФСБ). Возвращает текст для игрока. */
    private static String summonLaw(ServerPlayerEntity p, Wallet w, boolean wasTraced) {
        w.suspicion = 0;
        w.cops++;
        ServerWorld world = p.getServerWorld();
        int near = world.getEntitiesByClass(IronGolemEntity.class, p.getBoundingBox().expand(48),
            e -> e instanceof CopEntity || e instanceof AgentEntity).size();
        if (RND.nextInt(100) < FSB_CHANCE) {
            w.fsb++;
            int take = w.money * 4 / 5;
            w.money -= take;
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
            if (near < 4) for (int i = 0; i < 2; i++) spawnLaw(world, p, AGENT.create(world), "Агент ФСБ", i);
            ARREST.put(p.getUuid(), p.getServer().getTicks() + 60);
            return "§5Приехала ФСБ! Конфисковано 80% монет (" + take + "). Сейчас вас заберут в тюрьму!";
        }
        int take = w.money / 2;
        w.money -= take;
        if (near < 4) for (int i = 0; i < (wasTraced ? 2 : 1); i++) spawnLaw(world, p, COP.create(world), "Кубический участковый", i);
        return "§4Приехал участковый! Конфисковано 50% монет (" + take + ").";
    }

    private static void spawnLaw(ServerWorld world, ServerPlayerEntity p, IronGolemEntity e, String name, int i) {
        if (e == null) return;
        e.refreshPositionAndAngles(p.getX() + 3 + i * 2, p.getY(), p.getZ() + i, 0, 0);
        e.setCustomName(Text.literal(name));
        e.setAngryAt(p.getUuid());
        e.chooseRandomAngerTime();
        e.setTarget(p);
        world.spawnEntity(e);
    }

    // ---------- действия телефона ----------
    private static void handle(ServerPlayerEntity p, String action) {
        if (!hasPhone(p)) return;
        MinecraftServer server = p.getServer();
        WalletStore st = WalletStore.of(server);
        String key = st.keyOf(p.getUuid());
        Wallet w = st.wallet(key);
        List<ServerPlayerEntity> mem = members(server, st, key);
        Progress.rollQuests(w, server.getOverworld().getTimeOfDay() / 24000L);
        String msg = "";
        ServerPlayerEntity partner = null;
        String partnerMsg = "";

        if (JAIL.containsKey(p.getUuid()) || ARREST.containsKey(p.getUuid())) {
            msg = action.equals("refresh") ? "\u0001" : "§cВ тюрьме телефон отобрали!";
        } else if (action.equals("refresh")) {
            msg = "\u0001";
        } else if (action.equals("vip")) {
            if (w.vip != 0) {
                msg = "§7VIP уже разблокирован.";
            } else if (w.money < Data.VIP_COST) {
                msg = "§cДля VIP нужно " + Data.VIP_COST + " монет.";
            } else {
                w.money -= Data.VIP_COST;
                w.vip = 1;
                msg = "§6VIP разблокирован: " + Data.CLIENTS[Data.vipIndex()].name() + " ждёт вашего звонка!";
            }
        } else if (action.startsWith("call:")) {
            int id = num(action.substring(5));
            if (id >= 0 && id < Data.CLIENTS.length) {
                Data.Client cl = Data.CLIENTS[id];
                if (cl.vip() && w.vip == 0) {
                    msg = "§7Этот клиент только для VIP. Разблокируй его в списке звонков.";
                } else if (RND.nextInt(100) < cl.busy()) {
                    msg = "§7Гудки... " + cl.name() + " не берёт трубку. Попробуй позже или позвони другому.";
                } else {
                    Call c = new Call(id);
                    List<Integer> idx = new ArrayList<>();
                    for (int i = 0; i < cl.scenes().length; i++) idx.add(i);
                    Collections.shuffle(idx, RND);
                    c.scenes = new int[idx.size()];
                    for (int i = 0; i < idx.size(); i++) c.scenes[i] = idx.get(i);
                    if (prepare(c)) msg = "§7Плохая связь! Реплику слышно с помехами.";
                    CALLS.put(p.getUuid(), c);
                    w.calls++;
                    w.calledMask |= 1 << id;
                    Progress.quest(w, Data.Q_CALLS, 1);
                }
            }
        } else if (action.equals("hangup")) {
            Call c = CALLS.remove(p.getUuid());
            if (c != null) endCall(w, c);
        } else if (action.startsWith("say:")) {
            int n = num(action.substring(4));
            Call c = CALLS.get(p.getUuid());
            if (c == null || n < 0 || n >= Snapshot.OPTS) {
                msg = "§7Сначала позвони клиенту.";
            } else {
                Data.Client cl = Data.CLIENTS[c.client];
                boolean ended = false;
                c.trace += Math.max(2, 4 - (w.phoneLevel >= 2 ? 1 : 0) - (w.phoneLevel >= 4 ? 1 : 0));
                if (n == c.right) {
                    int got = earn(w, Math.max(1, cl.pay() / PAY_DIVIDER));
                    w.correct++;
                    c.correct++;
                    Progress.quest(w, Data.Q_CORRECT, 1);
                    c.doubt = Math.max(0, c.doubt - DOUBT_ON_RIGHT);
                    msg = "§aВерно! +" + got + " монет.";
                } else {
                    c.mistakes++;
                    c.doubt += Math.max(15, 35 - 4 * w.phoneLevel);
                    c.trace += TRACE_ON_MISTAKE;
                    w.suspicion += SUSPICION_ON_MISTAKE;
                    msg = "§c" + cl.name() + " засомневался. Подозрение растёт!";
                    if (w.suspicion >= 100) {
                        msg += " " + summonLaw(p, w, false);
                        ended = true;
                    } else if (c.doubt >= 100) {
                        msg = "§c" + cl.name() + " раскусил обман и бросает трубку!";
                        ended = true;
                    }
                }
                if (!ended && c.trace >= 100) {
                    msg += " " + traced(p, w);
                    ended = true;
                }
                if (!ended) {
                    c.round++;
                    if (c.round >= c.scenes.length) {
                        ended = true;
                        int bonus = earn(w, cl.pay());
                        msg += " §6" + cl.name() + " выговорился и доволен! Бонус +" + bonus;
                    } else if (prepare(c)) {
                        msg += " §7Плохая связь!";
                    }
                }
                if (ended) { CALLS.remove(p.getUuid()); endCall(w, c); }
            }
        } else if (action.startsWith("buy:")) {
            String pid = action.substring(4);
            for (int i = 0; i < Data.SHOP.length; i++) {
                Data.Product pr = Data.SHOP[i];
                if (!pr.id().equals(pid)) continue;
                Item item = ITEMS.get(pid);
                if (item == null || item == PHONE) break;
                int price = Data.shopPrice(i, w.bought[i]);
                if (w.money < price) { msg = "§cНе хватает монет (нужно " + price + ")."; break; }
                w.money -= price;
                w.bought[i]++;
                w.buys++;
                Progress.quest(w, Data.Q_BUY, 1);
                p.giveItemStack(new ItemStack(item));
                msg = "§bКуплено: " + pr.name() + "!";
                break;
            }
        } else if (action.startsWith("quest:")) {
            int i = num(action.substring(6));
            if (i >= 0 && i < 3) {
                Data.Quest q = Data.QUESTS[w.quests[i]];
                if (w.qclaim[i] == 0 && w.qprog[i] >= q.target()) {
                    w.qclaim[i] = 1;
                    w.money += q.reward();
                    msg = "§aЗадание выполнено! +" + q.reward() + " монет.";
                }
            }
        } else if (action.equals("upgrade")) {
            if (w.phoneLevel >= Data.PHONE_COST.length - 1) {
                msg = "§7Телефон уже на максимуме.";
            } else {
                int cost = Data.PHONE_COST[w.phoneLevel + 1];
                if (w.money < cost) {
                    msg = "§cНе хватает монет.";
                } else {
                    w.money -= cost;
                    w.phoneLevel++;
                    msg = "§bТеперь у вас: " + Data.PHONE_NAMES[w.phoneLevel] + "!";
                }
            }
        } else if (action.startsWith("office:")) {
            int i = num(action.substring(7));
            if (i >= 0 && i < 5) {
                if (w.office[i] >= Data.OFFICE_MAX) {
                    msg = "§7Уже максимум.";
                } else {
                    int cost = Data.officePrice(i, w.office[i]);
                    if (w.money < cost) {
                        msg = "§cНе хватает монет.";
                    } else {
                        w.money -= cost;
                        w.office[i]++;
                        msg = "§bОфис улучшен: " + Data.OFFICE[i].name() + " (ур. " + w.office[i] + ")";
                    }
                }
            }
        } else if (action.startsWith("sfx:")) {
            int i = num(action.substring(4));
            int now = server.getTicks();
            Integer last = SFX_LAST.get(p.getUuid());
            if (i < 0 || i >= Data.SFX.length) {
                // ничего
            } else if (last != null && now - last < SFX_COOLDOWN) {
                msg = "§7Эффект перезаряжается: ещё " + ((SFX_COOLDOWN - (now - last)) / 20 + 1) + " с.";
            } else {
                SFX_LAST.put(p.getUuid(), now);
                SoundEvent snd = switch (i) {
                    case 0 -> SoundEvents.ENTITY_CHICKEN_AMBIENT;
                    case 1 -> SoundEvents.ENTITY_DONKEY_AMBIENT;
                    case 2 -> SoundEvents.BLOCK_BELL_USE;
                    default -> SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER;
                };
                p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), snd, SoundCategory.PLAYERS, 1.0f, 1.0f);
                for (ServerPlayerEntity o : mem) {
                    if (o == p) continue;
                    Call oc = CALLS.get(o.getUuid());
                    if (oc == null) continue;
                    oc.doubt = Math.max(0, oc.doubt - 15);
                    w.helps++;
                    partner = o;
                    partnerMsg = "§b" + p.getName().getString() + " включил эффект «" + Data.SFX[i] + "»: сомнение -15!";
                    break;
                }
                msg = partner != null ? "§aДруг в звонке: эффект сработал, сомнение клиента -15."
                    : "§7Друг сейчас не в звонке, эффект просто прозвучал.";
            }
        }

        announce(w, mem);
        w.markDirty();
        sync(p, st, w, msg);
        if (partner != null) sync(partner, st, w, partnerMsg);
    }

    private static void sync(ServerPlayerEntity p, WalletStore st, Wallet w, String msg) {
        Call c = CALLS.get(p.getUuid());
        Snapshot s = new Snapshot();
        s.money = w.money; s.susp = w.suspicion; s.total = w.total; s.level = w.phoneLevel;
        s.calls = w.calls; s.correct = w.correct; s.good = w.good; s.cops = w.cops;
        s.helps = w.helps; s.buys = w.buys; s.boost = w.boost; s.ach = w.ach;
        s.fsb = w.fsb; s.traced = w.traced; s.vip = w.vip;
        for (int i = 0; i < 5; i++) s.office[i] = w.office[i];
        for (int i = 0; i < 3; i++) { s.q[i] = w.quests[i]; s.qp[i] = w.qprog[i]; s.qc[i] = w.qclaim[i]; }
        for (int i = 0; i < s.bought.length && i < w.bought.length; i++) s.bought[i] = w.bought[i];
        if (c != null) {
            s.dialog = c.client;
            s.doubt = c.doubt;
            s.trace = c.trace;
            s.line = c.line;
            for (int i = 0; i < Snapshot.OPTS; i++) s.opts[i] = c.opts[i];
        }
        s.team = st.teamName(p.getUuid());
        s.msg = msg;
        PacketByteBuf buf = PacketByteBufs.create();
        s.write(buf);
        ServerPlayNetworking.send(p, STATE, buf);
    }
}
