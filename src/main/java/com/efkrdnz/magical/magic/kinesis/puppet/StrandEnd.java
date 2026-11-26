package com.efkrdnz.magical.magic.kinesis.puppet;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * What the far end of a string is in: a point of a body, kept as how high up it and which way round it is so that both
 * sides read it off the body, or a face of a block, or nothing yet.
 *
 * @param entity -1 for none
 * @param where  in a body, how high up of it, how far round from its facing and how far out of its middle; else where
 */
public record StrandEnd(int entity, boolean isBlock, Vec3 where) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StrandEnd> CODEC = StreamCodec.of(
            (buf, end) -> {
                buf.writeVarInt(end.entity);
                buf.writeBoolean(end.isBlock);
                Vec3.STREAM_CODEC.encode(buf, end.where);
            },
            buf -> new StrandEnd(buf.readVarInt(), buf.readBoolean(), Vec3.STREAM_CODEC.decode(buf)));

    public static StrandEnd air(Vec3 where) {
        return new StrandEnd(-1, false, where);
    }

    public static StrandEnd block(Vec3 where) {
        return new StrandEnd(-1, true, where);
    }

    public static StrandEnd in(Entity body, Vec3 point) {
        return new StrandEnd(body.getId(), false, part(point.subtract(body.position()), body.getYRot(), body.getBbWidth(), body.getBbHeight()));
    }

    public boolean isBody() {
        return entity >= 0;
    }

    /** Where it is in the world now; {@code body} is the one it is in, if it is in one. */
    public Vec3 at(Entity body, float partial) {
        if (body == null) {
            return where;
        }
        return body.getPosition(partial).add(off(where, Mth.rotLerp(partial, body.yRotO, body.getYRot()), body.getBbWidth(), body.getBbHeight()));
    }

    /** A point off a body's feet, as a part of it. */
    static Vec3 part(Vec3 off, float yaw, double width, double height) {
        double out = Math.sqrt(off.x * off.x + off.z * off.z);
        double round = out < 1.0E-6D ? 0.0D : Math.atan2(-off.x, off.z) - Math.toRadians(yaw);
        return new Vec3(Mth.clamp(off.y / height, 0.05D, 1.0D), round, Math.min(1.0D, out / (width * 0.5D)));
    }

    static Vec3 off(Vec3 part, float yaw, double width, double height) {
        double round = part.y + Math.toRadians(yaw);
        double out = part.z * width * 0.5D;
        return new Vec3(-Math.sin(round) * out, part.x * height, Math.cos(round) * out);
    }
}
