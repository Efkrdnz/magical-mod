package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = MagicalMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class MagicalEntityEvents {
    private MagicalEntityEvents() {}

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MagicalEntities.UNWAKING_GOD.get(), com.efkrdnz.magical.boss.unwaking.UnwakingGodEntity.createAttributes().build());
        event.put(MagicalEntities.MAGIC_OPPONENT.get(), MagicOpponentEntity.createAttributes().build());
        event.put(MagicalEntities.TRAINING_DUMMY.get(), com.efkrdnz.magical.entity.TrainingDummyEntity.createAttributes().build());
        event.put(MagicalEntities.EFFIGY.get(), com.efkrdnz.magical.entity.fx.EffigyEntity.createAttributes().build());
        event.put(MagicalEntities.SPIRIT_WOLF.get(), com.efkrdnz.magical.entity.fx.SpiritWolfEntity.createAttributes().build());
        event.put(MagicalEntities.POLYMORPH_SHELL.get(), com.efkrdnz.magical.entity.fx.PolymorphShellEntity.createAttributes().build());
        event.put(MagicalEntities.FIGMENT.get(), com.efkrdnz.magical.entity.mind.FigmentEntity.createAttributes().build());
        event.put(MagicalEntities.SLEEPER.get(), com.efkrdnz.magical.entity.mind.SleeperEntity.createAttributes().build());
        event.put(MagicalEntities.GOLEM.get(), com.efkrdnz.magical.entity.golem.GolemEntity.createAttributes().build());
        event.put(MagicalEntities.GOLEM_TITAN.get(), com.efkrdnz.magical.entity.golem.GolemEntity.createAttributes().build());
        event.put(MagicalEntities.LACUNA.get(), com.efkrdnz.magical.boss.lacuna.LacunaEntity.createAttributes().build());
        event.put(MagicalEntities.SOUL_GOLEM.get(), com.efkrdnz.magical.entity.soul.SoulGolemEntity.createAttributes().build());
    }
}
