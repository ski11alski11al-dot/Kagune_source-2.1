package dev.kagune.common;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Кофе: Сила II на минуту, но только для владельцев кагуне. */
public class CoffeeItem extends Item {
    public CoffeeItem() { super(new Item.Properties().stacksTo(16)); }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
    @Override public int getUseDuration(ItemStack s) { return 32; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer p && PlayerData.getType(p) != null) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
            p.displayClientMessage(Component.translatable("message.kagune.coffee"), true);
        }
        if (!(entity instanceof Player pl && pl.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }
}
