package com.animepowers.network;

import com.animepowers.AnimePowersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AnimePowersMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, Packets.C2SUse.class, Packets.C2SUse::encode, Packets.C2SUse::decode, Packets.C2SUse::handle);
        CHANNEL.registerMessage(id++, Packets.S2CCooldown.class, Packets.S2CCooldown::encode, Packets.S2CCooldown::decode, Packets.S2CCooldown::handle);
        CHANNEL.registerMessage(id++, Packets.S2CTimeStop.class, Packets.S2CTimeStop::encode, Packets.S2CTimeStop::decode, Packets.S2CTimeStop::handle);
        CHANNEL.registerMessage(id++, Packets.S2CFx.class, Packets.S2CFx::encode, Packets.S2CFx::decode, Packets.S2CFx::handle);
    }

    public static void sendTo(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendNear(ServerLevel level, Vec3 pos, double range, Object msg) {
        CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, range, level.dimension())), msg);
    }

    public static void sendTrackingAndSelf(Entity entity, Object msg) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), msg);
    }

    private Net() {}
}
