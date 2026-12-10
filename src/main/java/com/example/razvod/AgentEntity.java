package com.example.razvod;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.world.World;

/** Агент ФСБ: приходит редко, зато бьёт сильнее участкового. */
public class AgentEntity extends IronGolemEntity {
    public AgentEntity(EntityType<? extends IronGolemEntity> type, World world) { super(type, world); }

    @Override
    public void tick() {
        super.tick();
        if (age > 6000) discard();
    }
}
