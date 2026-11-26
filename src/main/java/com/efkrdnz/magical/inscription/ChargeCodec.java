package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.registry.MagicalDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** The {@link Charge} of an item: saved, sent, and read off a stack. What is out of range is dropped by the charge itself. */
public final class ChargeCodec {
    private record Battery(int cell, int mana) {
        private static final Codec<Battery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("cell").forGetter(Battery::cell),
                Codec.INT.fieldOf("mana").forGetter(Battery::mana)).apply(instance, Battery::new));
    }

    public static final Codec<Charge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Battery.CODEC.listOf().optionalFieldOf("mana", List.of()).forGetter(ChargeCodec::batteries),
            Codec.BOOL.optionalFieldOf("switched", false).forGetter(Charge::switched),
            Codec.BOOL.optionalFieldOf("pulled", false).forGetter(Charge::pulled),
            Codec.INT.listOf().optionalFieldOf("scorched", List.of()).forGetter(charge -> List.copyOf(charge.scorched())))
            .apply(instance, ChargeCodec::of));

    public static final StreamCodec<ByteBuf, Charge> STREAM = StreamCodec.of(ChargeCodec::write, ChargeCodec::read);

    private ChargeCodec() {
    }

    private static List<Battery> batteries(Charge charge) {
        return charge.mana().entrySet().stream().map(entry -> new Battery(entry.getKey(), entry.getValue())).toList();
    }

    private static Charge of(List<Battery> batteries, boolean switched, boolean pulled, List<Integer> scorched) {
        Map<Integer, Integer> mana = new TreeMap<>();
        batteries.forEach(battery -> mana.put(battery.cell(), battery.mana()));
        return new Charge(mana, switched, pulled, Set.copyOf(scorched));
    }

    private static void write(ByteBuf buf, Charge charge) {
        buf.writeByte((charge.switched() ? 1 : 0) | (charge.pulled() ? 2 : 0));
        buf.writeByte(charge.mana().size());
        charge.mana().forEach((cell, amount) -> {
            buf.writeByte(cell);
            VarInt.write(buf, amount);
        });
        buf.writeByte(charge.scorched().size());
        charge.scorched().forEach(buf::writeByte);
    }

    private static Charge read(ByteBuf buf) {
        int flags = buf.readByte();
        Map<Integer, Integer> mana = new TreeMap<>();
        for (int left = counted(buf); left > 0; left--) {
            mana.put((int) buf.readUnsignedByte(), VarInt.read(buf));
        }
        Set<Integer> scorched = new TreeSet<>();
        for (int left = counted(buf); left > 0; left--) {
            scorched.add((int) buf.readUnsignedByte());
        }
        return new Charge(mana, (flags & 1) != 0, (flags & 2) != 0, scorched);
    }

    private static int counted(ByteBuf buf) {
        int count = buf.readUnsignedByte();
        if (count > buf.readableBytes()) {
            throw new DecoderException("A charge of " + count + " where there is not that much");
        }
        return count;
    }

    public static Charge of(ItemStack stack) {
        Charge charge = stack.get(MagicalDataComponents.INSCRIPTION_CHARGE.get());
        return charge == null ? Charge.EMPTY : charge;
    }

    /** Written only when it is another one: a component that is set is a stack that is sent. */
    public static void set(ItemStack stack, Charge charge) {
        if (charge.equals(of(stack))) {
            return;
        }
        if (charge.isEmpty()) {
            stack.remove(MagicalDataComponents.INSCRIPTION_CHARGE.get());
        } else {
            stack.set(MagicalDataComponents.INSCRIPTION_CHARGE.get(), charge);
        }
    }

    /** The circuit of this item as it is now, without what is scorched; null when nothing is cut into it. */
    public static Circuit circuit(ItemStack stack) {
        Inscription inscription = Inscription.of(stack);
        return inscription == null ? null : inscription.circuit(of(stack).scorched());
    }
}
