package com.example.razvod;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.world.World;

/** Свинья-снаряд для свиного лука: сама исчезает, чтобы не засорять сервер. */
public class ProjectilePig extends PigEntity {
    public ProjectilePig(EntityType<? extends PigEntity> type, World world) { super(type, world); }

    @Override
    public void tick() {
        super.tick();
        if (age > 200) discard();
    }
}
