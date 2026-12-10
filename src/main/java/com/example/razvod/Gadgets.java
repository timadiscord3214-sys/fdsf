package com.example.razvod;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

public final class Gadgets {
    private Gadgets() {}

    static Vec3d target(PlayerEntity u, double dist) {
        HitResult h = u.raycast(dist, 0f, false);
        return h.getPos();
    }

    /** Предмет, который срабатывает по правому клику (только на сервере). */
    abstract static class Gadget extends Item {
        final int cooldown;
        Gadget(Item.Settings s, int cooldown) { super(s); this.cooldown = cooldown; }
        abstract void activate(World world, PlayerEntity user);

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (!world.isClient) activate(world, user);
            user.getItemCooldownManager().set(this, cooldown);
            return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
        }
    }

    static Item gadget(int cooldown, BiConsumer<World, PlayerEntity> action) {
        return new Gadget(new Item.Settings().maxCount(1), cooldown) {
            @Override void activate(World w, PlayerEntity u) { action.accept(w, u); }
        };
    }

    /** Предмет, который работает, пока лежит в руке. */
    static class Hold extends Item {
        final BiConsumer<World, Entity> tick;
        Hold(Item.Settings s, BiConsumer<World, Entity> tick) { super(s); this.tick = tick; }

        @Override
        public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
            if (selected && !world.isClient) tick.accept(world, entity);
        }
    }

    // ---------- правый клик ----------
    public static final Item PIG_BOW = gadget(10, (w, u) -> {
        ProjectilePig pig = Razvod.PROJECTILE_PIG.create(w);
        if (pig == null) return;
        Vec3d look = u.getRotationVec(1.0f);
        pig.refreshPositionAndAngles(u.getX() + look.x, u.getEyeY() - 0.3 + look.y, u.getZ() + look.z, u.getYaw(), 0);
        pig.setVelocity(look.multiply(2.2));
        pig.setHealth(1.0f);
        w.spawnEntity(pig);
    });

    public static final Item THUNDER_STAFF = gadget(40, (w, u) -> {
        Vec3d p = target(u, 64);
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(p);
        w.spawnEntity(bolt);
    });

    public static final Item MELON_LAUNCHER = gadget(30, (w, u) -> {
        Vec3d p = target(u, 64);
        w.createExplosion(u, p.x, p.y, p.z, 3.0f, World.ExplosionSourceType.TNT);
    });

    public static final Item DYNAMITE_ROD = gadget(40, (w, u) -> {
        Vec3d p = target(u, 40);
        TntEntity tnt = new TntEntity(w, p.x, p.y + 0.5, p.z, u);
        tnt.setFuse(30);
        w.spawnEntity(tnt);
    });

    public static final Item TRAMPOLINE = gadget(20, (w, u) -> {
        u.addVelocity(0, 1.6, 0);
        u.velocityModified = true;
        u.fallDistance = 0;
        u.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0));
    });

    public static final Item BUCKET_JETPACK = gadget(15, (w, u) -> {
        Vec3d l = u.getRotationVec(1.0f);
        u.setVelocity(l.x * 1.5, Math.max(l.y * 1.5, 0.3) + 0.3, l.z * 1.5);
        u.velocityModified = true;
        u.fallDistance = 0;
        u.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
    });

    public static final Item INVIS_HAT = gadget(1800, (w, u) ->
        u.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 2400, 0, false, false, true)));

    public static final Item BATTLE_WHISTLE = gadget(600, (w, u) -> {
        for (int i = 0; i < 5; i++) {
            CombatChicken c = Razvod.COMBAT_CHICKEN.create(w);
            if (c == null) continue;
            c.refreshPositionAndAngles(u.getX() + u.getRandom().nextDouble() * 3 - 1.5, u.getY(),
                u.getZ() + u.getRandom().nextDouble() * 3 - 1.5, 0, 0);
            c.setCustomName(Text.literal("Боевая курица"));
            c.setGlowing(true);
            w.spawnEntity(c);
        }
    });

    public static final Item NIGHT_GOGGLES = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        if (e instanceof LivingEntity l) l.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 260, 0, false, false, false));
    });

    public static final Item SPRING_BOOTS = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        if (e instanceof LivingEntity l) {
            l.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 20, 4, false, false, false));
            l.fallDistance = 0;
        }
    });

    public static final Item FLIPPERS = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        if (e instanceof LivingEntity l) {
            l.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 20, 1, false, false, false));
            l.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 40, 0, false, false, false));
        }
    });

    private static final StatusEffect[] LUCK_GOOD = {StatusEffects.REGENERATION, StatusEffects.STRENGTH,
        StatusEffects.SPEED, StatusEffects.LUCK, StatusEffects.RESISTANCE, StatusEffects.HASTE};
    private static final StatusEffect[] LUCK_BAD = {StatusEffects.LEVITATION, StatusEffects.NAUSEA,
        StatusEffects.SLOWNESS, StatusEffects.BLINDNESS};

    public static final Item LUCK_CUBE = gadget(100, (w, u) -> {
        boolean good = u.getRandom().nextInt(100) < 65;
        StatusEffect[] pool = good ? LUCK_GOOD : LUCK_BAD;
        StatusEffect eff = pool[u.getRandom().nextInt(pool.length)];
        u.addStatusEffect(new StatusEffectInstance(eff, good ? 600 : 80, 0));
        u.sendMessage(Text.literal(good ? "§aКубик выпал удачно!" : "§cНе повезло... Кубик шутит."), true);
    });

    // ---------- новые предметы ----------
    public static final Item GRAPPLE_HOOK = gadget(30, (w, u) -> {
        Vec3d p = target(u, 40);
        Vec3d d = p.subtract(u.getPos());
        if (d.lengthSquared() < 1) return;
        Vec3d v = d.normalize().multiply(1.8);
        u.setVelocity(v.x, v.y + 0.3, v.z);
        u.velocityModified = true;
        u.fallDistance = 0;
    });

    public static final Item FIRE_WAND = gadget(15, (w, u) -> {
        Vec3d l = u.getRotationVec(1.0f);
        SmallFireballEntity f = new SmallFireballEntity(w, u, l.x, l.y, l.z);
        f.setPosition(u.getX() + l.x, u.getEyeY() + l.y * 0.5, u.getZ() + l.z);
        w.spawnEntity(f);
    });

    public static final Item ICE_STAFF = gadget(60, (w, u) -> {
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, u.getBoundingBox().expand(6), x -> x != u)) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 4));
            e.setFrozenTicks(300);
        }
        u.sendMessage(Text.literal("§bБрр! Всё вокруг заморожено."), true);
    });

    public static final Item ENDER_DONUT = gadget(100, (w, u) -> {
        Vec3d p = target(u, 25);
        u.requestTeleport(p.x, p.y, p.z);
        u.fallDistance = 0;
    });

    public static final Item MEGAPHONE = gadget(80, (w, u) -> {
        w.playSound(null, u.getX(), u.getY(), u.getZ(), SoundEvents.ENTITY_GOAT_SCREAMING_AMBIENT, SoundCategory.PLAYERS, 2.0f, 1.0f);
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, u.getBoundingBox().expand(8), x -> x != u)) {
            Vec3d d = e.getPos().subtract(u.getPos());
            if (d.lengthSquared() < 0.01) continue;
            d = d.normalize().multiply(1.5);
            e.addVelocity(d.x, 0.5, d.z);
            e.velocityModified = true;
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0));
        }
    });

    public static final Item EXTINGUISHER = gadget(40, (w, u) -> {
        u.extinguish();
        u.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 200, 0));
        u.sendMessage(Text.literal("§bПшшш! Огонь потушен."), true);
    });

    public static final Item POPPER = gadget(60, (w, u) -> {
        for (int i = 0; i < 3; i++) {
            ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
            NbtCompound tag = fw.getOrCreateSubNbt("Fireworks");
            tag.putByte("Flight", (byte) 1);
            NbtList list = new NbtList();
            NbtCompound ex = new NbtCompound();
            ex.putByte("Type", (byte) 1);
            ex.putIntArray("Colors", new int[]{0xFF3030, 0xFFE040, 0x40C0FF, 0x60E060});
            list.add(ex);
            tag.put("Explosions", list);
            w.spawnEntity(new FireworkRocketEntity(w, u.getX() + i - 1, u.getY() + 1, u.getZ(), fw));
        }
    });

    // ---------- работает в руке ----------
    public static final Item SPEED_SLIPPERS = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        if (e instanceof LivingEntity l) l.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20, 5, false, false, false));
    });

    public static final Item CHICKEN_PARACHUTE = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        if (e instanceof LivingEntity l) l.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 20, 0, false, false, false));
    });

    public static final Item MAGNET = new Hold(new Item.Settings().maxCount(1), (w, e) -> {
        for (ItemEntity i : w.getEntitiesByClass(ItemEntity.class, e.getBoundingBox().expand(10), x -> true)) {
            Vec3d d = e.getPos().subtract(i.getPos());
            if (d.lengthSquared() > 1.5) {
                i.setVelocity(i.getVelocity().add(d.normalize().multiply(0.12)));
                i.velocityModified = true;
            }
        }
    });

    // ---------- удар / использование на мобе ----------
    public static class Banhammer extends SwordItem {
        public Banhammer(Item.Settings s) { super(ToolMaterials.WOOD, 1, -2.4f, s); }

        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.addVelocity(0, 2.5, 0);
            target.velocityModified = true;
            return super.postHit(stack, target, attacker);
        }
    }

    public static class SausageSword extends SwordItem {
        public SausageSword(Item.Settings s) { super(ToolMaterials.NETHERITE, 10, -2.0f, s); }
    }

    public static class Glove extends Item {
        public Glove(Item.Settings s) { super(s); }

        @Override
        public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
            if (user instanceof ServerPlayerEntity) {
                Vec3d l = user.getRotationVec(1.0f);
                entity.setVelocity(l.x * 3, 0.8 + Math.max(l.y, 0) * 2, l.z * 3);
                entity.velocityModified = true;
            }
            user.getItemCooldownManager().set(this, 20);
            return ActionResult.SUCCESS;
        }
    }

    public static class ShrinkRay extends Item {
        public ShrinkRay(Item.Settings s) { super(s); }

        @Override
        public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
            if (user instanceof ServerPlayerEntity sp) {
                if (entity instanceof PassiveEntity pe) {
                    pe.setBaby(true);
                    sp.sendMessage(Text.literal("§aБзззт! Моб уменьшен."), true);
                } else if (entity instanceof ZombieEntity z) {
                    z.setBaby(true);
                    sp.sendMessage(Text.literal("§aБзззт! Зомби уменьшен."), true);
                } else {
                    sp.sendMessage(Text.literal("§7Этот моб не уменьшается."), true);
                }
            }
            user.getItemCooldownManager().set(this, 10);
            return ActionResult.SUCCESS;
        }
    }

    // ---------- божественные инструменты ----------
    public static class GodShovel extends ShovelItem {
        public GodShovel(Item.Settings s) { super(ToolMaterials.NETHERITE, 1.5f, -3.0f, s); }

        @Override
        public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) { return 10000f; }
    }

    public static class GodAxe extends AxeItem {
        public GodAxe(Item.Settings s) { super(ToolMaterials.NETHERITE, 5.0f, -3.0f, s); }

        @Override
        public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) { return 10000f; }

        @Override
        public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
            if (!world.isClient && state.isIn(BlockTags.LOGS)) {
                Deque<BlockPos> queue = new ArrayDeque<>();
                Set<BlockPos> seen = new HashSet<>();
                queue.add(pos);
                seen.add(pos);
                int broken = 0;
                while (!queue.isEmpty() && broken < 300) {
                    BlockPos c = queue.poll();
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dy = -1; dy <= 1; dy++)
                            for (int dz = -1; dz <= 1; dz++) {
                                BlockPos n = c.add(dx, dy, dz);
                                if (!seen.add(n)) continue;
                                if (world.getBlockState(n).isIn(BlockTags.LOGS)) {
                                    world.breakBlock(n, true, miner);
                                    queue.add(n);
                                    broken++;
                                }
                            }
                }
            }
            return super.postMine(stack, world, state, pos, miner);
        }
    }
}
