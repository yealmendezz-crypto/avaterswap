package com.avatarswap.mixin;

import com.avatarswap.AvatarManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void avatarswap$swapSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        // never touch your own skin
        if (self.isLocalPlayer()) return;

        Identifier tex = AvatarManager.textureFor(self.getName().getString());
        if (tex == null) return;

        PlayerSkin o = cir.getReturnValue();
        // keep the player's own cape/elytra/model, only swap the body texture
        cir.setReturnValue(new PlayerSkin(
                new ClientAsset.ResourceTexture(tex, tex),
                o.cape(), o.elytra(), o.model(), o.secure()));
    }
}
