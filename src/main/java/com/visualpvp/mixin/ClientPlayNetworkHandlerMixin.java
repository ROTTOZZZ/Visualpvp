package com.visualpvp.mixin;

import com.visualpvp.TpsTracker;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
    // require = 0: Falls die Methode in einer Version anders heisst, startet die Mod trotzdem
    // (die TPS-Anzeige bleibt dann bei "--").
    @Inject(method = "onWorldTimeUpdate", at = @At("HEAD"), require = 0)
    private void visualpvp$onWorldTimeUpdate(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        TpsTracker.onTimePacket();
    }
}
