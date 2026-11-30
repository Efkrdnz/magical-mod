package com.efkrdnz.magical.entity.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.golem.GolemRank;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * A titan: a golem of rank 6 or 7 carrying two or three attributes - the boss. Everything it does is
 * in {@link GolemEntity}, keyed on {@link GolemRank#titan()}; this type is its own so it has its own
 * name, egg, loot and place in a summon, and so a titan's rank can never fall to a common golem's and
 * a common golem's never rise to a titan's.
 *
 * <p>One spawned with nothing chosen is rank 6 seven times in ten, and its attributes are drawn
 * without repeats.
 */
public class GolemTitanEntity extends GolemEntity {
    public GolemTitanEntity(EntityType<? extends GolemTitanEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void chooseAtRandom(DifficultyInstance difficulty) {
        int rank = random.nextFloat() < 0.7F ? GolemRank.TITAN_MIN : GolemRank.MAX;
        List<MagicAttribute> all = new ArrayList<>(Arrays.asList(MagicAttribute.values()));
        Collections.shuffle(all, new java.util.Random(random.nextLong()));
        setup(all.subList(0, GolemRank.of(rank).attributes()), rank);
    }

    @Override
    protected int clampRank(int rank) {
        return Math.max(GolemRank.TITAN_MIN, Math.min(GolemRank.MAX, rank));
    }

    @Override
    protected Component getTypeName() {
        List<MagicAttribute> attributes = attributes();
        Object[] names = attributes.stream().map(GolemEntity::attributeName).toArray();
        return switch (names.length) {
            case 1 -> Component.translatable("entity.magical.golem_titan.named1", names);
            case 2 -> Component.translatable("entity.magical.golem_titan.named2", names);
            default -> Component.translatable("entity.magical.golem_titan.named3", names);
        };
    }
}
