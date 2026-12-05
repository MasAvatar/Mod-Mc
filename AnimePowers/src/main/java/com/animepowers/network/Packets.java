package com.animepowers.network;

import com.animepowers.client.ClientHooks;
import com.animepowers.power.PowerManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public final class Packets {
    private Packets() {}

    /** Client asks the server to use a power. */
    public static final class C2SUse {
        public final int index;

        public C2SUse(int index) { this.index = index; }

        public static void encode(C2SUse m, FriendlyByteBuf buf) { buf.writeVarInt(m.index); }

        public static C2SUse decode(FriendlyByteBuf buf) { return new C2SUse(buf.readVarInt()); }

        public static void handle(C2SUse m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p != null) PowerManager.tryUse(p, m.index);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Server tells the client a power went on cooldown. */
    public static final class S2CCooldown {
        public final int index;
        public final int ticks;

        public S2CCooldown(int index, int ticks) { this.index = index; this.ticks = ticks; }

        public static void encode(S2CCooldown m, FriendlyByteBuf buf) { buf.writeVarInt(m.index); buf.writeVarInt(m.ticks); }

        public static S2CCooldown decode(FriendlyByteBuf buf) { return new S2CCooldown(buf.readVarInt(), buf.readVarInt()); }

        public static void handle(S2CCooldown m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.cooldown(m.index, m.ticks)));
            ctx.setPacketHandled(true);
        }
    }

    /** A time stop bubble was created. */
    public static final class S2CTimeStop {
        public final UUID owner;
        public final double x, y, z, radius;
        public final int ticks;
        public final boolean sakuya;

        public S2CTimeStop(UUID owner, Vec3 c, double radius, int ticks, boolean sakuya) {
            this(owner, c.x, c.y, c.z, radius, ticks, sakuya);
        }

        public S2CTimeStop(UUID owner, double x, double y, double z, double radius, int ticks, boolean sakuya) {
            this.owner = owner; this.x = x; this.y = y; this.z = z;
            this.radius = radius; this.ticks = ticks; this.sakuya = sakuya;
        }

        public static void encode(S2CTimeStop m, FriendlyByteBuf buf) {
            buf.writeUUID(m.owner);
            buf.writeDouble(m.x); buf.writeDouble(m.y); buf.writeDouble(m.z);
            buf.writeDouble(m.radius);
            buf.writeVarInt(m.ticks);
            buf.writeBoolean(m.sakuya);
        }

        public static S2CTimeStop decode(FriendlyByteBuf buf) {
            return new S2CTimeStop(buf.readUUID(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readVarInt(), buf.readBoolean());
        }

        public static void handle(S2CTimeStop m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.timeStop(m)));
            ctx.setPacketHandled(true);
        }
    }

    /** Generic visual effect: camera shake, screen flash, player arm pose. */
    public static final class S2CFx {
        public static final byte SHAKE = 0;  // a = intensity*100, b = ticks
        public static final byte FLASH = 1;  // a = argb, b = ticks
        public static final byte POSE = 2;   // id = player, a = pose id, b = ticks

        public final byte kind;
        public final UUID id;
        public final int a, b;

        public S2CFx(byte kind, UUID id, int a, int b) {
            this.kind = kind; this.id = id; this.a = a; this.b = b;
        }

        public static void encode(S2CFx m, FriendlyByteBuf buf) {
            buf.writeByte(m.kind);
            buf.writeUUID(m.id);
            buf.writeInt(m.a);
            buf.writeVarInt(m.b);
        }

        public static S2CFx decode(FriendlyByteBuf buf) {
            return new S2CFx(buf.readByte(), buf.readUUID(), buf.readInt(), buf.readVarInt());
        }

        public static void handle(S2CFx m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.fx(m)));
            ctx.setPacketHandled(true);
        }
    }
}
