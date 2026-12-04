package com.avatarswap.mixin;

import com.avatarswap.AvatarManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws your held pickaxe as your favorite pickaxe. Visual only: the real item is unchanged. */
@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
    @Unique private static boolean avatarswap$busy;

    @Inject(method = "updateForLiving", at = @At("HEAD"), cancellable = true)
    private void avatarswap$swapPickaxe(ItemStackRenderState state, ItemStack stack,
                                        ItemDisplayContext ctx, LivingEntity entity, CallbackInfo ci) {
        if (avatarswap$busy || entity != Minecraft.getInstance().player) return;
        if (!stack.is(ItemTags.PICKAXES)) return;
        Item item = AvatarManager.pickaxeItem();
        if (item == null || stack.is(item)) return;

        avatarswap$busy = true;
        try {
            ((ItemModelResolver) (Object) this).updateForLiving(state, new ItemStack(item), ctx, entity);
        } finally {
            avatarswap$busy = false;
        }
        ci.cancel();
    }
}
