package com.efkrdnz.magical.client.rend;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pieces of the air: flat splinters that tumble, each a window on the world a little off. Where one is and
 * how it is turned is a function of its number and the time alone, so nothing is kept between frames.
 */
final class RendShards {
    private static final float GOLDEN = 2.3999632F;

    private record Shard(Vec3 at, float size, float length, Quaternionf turned, float tint, float alpha) {}

    private final List<Shard> shards = new ArrayList<>();
    private final Vec3 camera;
    private final Quaternionf toView;

    RendShards(Vec3 camera, Quaternionf cameraRotation) {
        this.camera = camera;
        this.toView = cameraRotation.conjugate(new Quaternionf());
    }

    boolean isEmpty() {
        return shards.isEmpty();
    }

    static float hash(int n, float salt) {
        double x = Math.sin(n * 127.1D + salt * 311.7D) * 43758.5453D;
        return (float) (x - Math.floor(x));
    }

    void add(Vec3 at, int number, float size, float spin, float alpha) {
        if (alpha <= 0.02F || at.distanceToSqr(camera) < 0.25D) {
            return;
        }
        Quaternionf turned = new Quaternionf()
                .rotateAxis(number * GOLDEN + spin * (0.6F + hash(number, 1.0F)), axis(number))
                .rotateY(hash(number, 4.0F) * Mth.TWO_PI);
        shards.add(new Shard(at, size * (0.5F + hash(number, 5.0F)), 1.0F + 1.6F * hash(number, 6.0F), turned, hash(number, 7.0F), alpha));
    }

    private static Vector3f axis(int number) {
        Vector3f axis = new Vector3f(hash(number, 2.0F) - 0.5F, hash(number, 3.0F) - 0.5F, hash(number, 8.0F) - 0.5F);
        return axis.lengthSquared() < 1.0E-4F ? axis.set(0.0F, 1.0F, 0.0F) : axis.normalize();
    }

    void write(BufferBuilder builder) {
        for (Shard shard : shards) {
            Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F).rotate(shard.turned()).rotate(toView);
            int red = channel(normal.x * 0.5F + 0.5F);
            int green = channel(normal.y * 0.5F + 0.5F);
            int blue = channel(shard.tint());
            int alpha = channel(shard.alpha());
            corner(builder, shard, -0.5F, -0.4F, 1.0F, 0.0F, red, green, blue, alpha);
            corner(builder, shard, 0.45F, -0.25F - 0.3F * shard.tint(), 0.0F, 1.0F, red, green, blue, alpha);
            corner(builder, shard, 0.15F - 0.4F * shard.tint(), 0.7F, 0.0F, 0.0F, red, green, blue, alpha);
        }
    }

    private void corner(BufferBuilder builder, Shard shard, float x, float y, float u, float v, int red, int green, int blue, int alpha) {
        Vector3f at = new Vector3f(x, y * shard.length(), 0.0F).mul(shard.size()).rotate(shard.turned());
        builder.addVertex((float) (shard.at().x - camera.x) + at.x, (float) (shard.at().y - camera.y) + at.y, (float) (shard.at().z - camera.z) + at.z)
                .setUv(u, v).setColor(red, green, blue, alpha);
    }

    private static int channel(float value) {
        return Mth.clamp((int) (value * 255.0F), 0, 255);
    }
}
