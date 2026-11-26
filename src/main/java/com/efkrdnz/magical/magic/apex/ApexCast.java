package com.efkrdnz.magical.magic.apex;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import com.efkrdnz.magical.magic.MagicSkillDefinition;

/** Server-only state of one live catastrophe. Nothing here is saved. */
public final class ApexCast {
    private final UUID controller;
    private final ServerPlayer caster;
    private final MagicSkillDefinition skill;
    private final CatastropheTimeline timeline;
    private final ApexTerrain terrain;
    private final Acquittal acquittal = new Acquittal();
    private final ApexCounter counter = new ApexCounter();
    private final Map<UUID, Float> scorch = new HashMap<>();
    private final Map<UUID, Float> rime = new HashMap<>();
    private List<LivingEntity> victims = List.of();
    private long victimsAt = Long.MIN_VALUE;
    private AABB victimsBox;
    private Object rules;

    ApexCast(UUID controller, ServerPlayer caster, MagicSkillDefinition skill,
            CatastropheTimeline timeline, ApexTerrain terrain) {
        this.controller = controller;
        this.caster = caster;
        this.skill = skill;
        this.timeline = timeline;
        this.terrain = terrain;
    }

    public UUID controller() { return controller; }
    public ServerPlayer caster() { return caster; }
    public MagicSkillDefinition skill() { return skill; }
    public CatastropheTimeline timeline() { return timeline; }
    public ApexTerrain terrain() { return terrain; }
    public Acquittal acquittal() { return acquittal; }
    public ApexCounter counter() { return counter; }
    public Map<UUID, Float> scorch() { return scorch; }
    public Map<UUID, Float> rime() { return rime; }

    /**
     * A controller that is not an entity of its own (Equinox rides a {@code SpellEffectEntity}, whose
     * behaviour is stateless) keeps its server-side working state here, made once and dropped with the cast.
     */
    @SuppressWarnings("unchecked")
    public <T> T rules(java.util.function.Supplier<T> make) {
        if (rules == null) {
            rules = make.get();
        }
        return (T) rules;
    }

    /** One body scan every five ticks; every rule in the cast reads this same capped list. */
    public List<LivingEntity> victims(AABB box) {
        long now = caster.serverLevel().getGameTime();
        if (victimsBox == null || victimsAt + 5 <= now || !victimsBox.equals(box)) {
            victims = ApexVictims.scan(caster.serverLevel(), this, box);
            victimsAt = now;
            victimsBox = box;
        }
        return victims;
    }
}
