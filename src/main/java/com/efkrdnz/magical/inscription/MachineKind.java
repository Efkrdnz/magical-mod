package com.efkrdnz.magical.inscription;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a machine does with the circuit in its core. */
public enum MachineKind implements StringRepresentable {
    /** A head that turns to what it sees and casts at it. */
    TURRET,
    /** A redstone gate: a signal out of its front while an End of its circuit is lit. */
    RELAY;

    public static final Codec<MachineKind> CODEC = StringRepresentable.fromEnum(MachineKind::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
