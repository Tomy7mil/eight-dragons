package dragonordeal.mixin;

import dragonordeal.Doors;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The address by which somebody has come in: each may have used another one. */
@Mixin(ServerHandshakePacketListenerImpl.class)
public abstract class HandshakeMixin {
    @Shadow
    @Final
    private Connection connection;

    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void dragon_ordeal$door(ClientIntentionPacket packet, CallbackInfo info) {
        Doors.came(this.connection, packet.hostName(), packet.port());
    }
}
