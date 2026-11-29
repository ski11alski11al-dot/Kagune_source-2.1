package dev.kagune.common;

import dev.kagune.net.Sync;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** «Паразит»: при употреблении выдаёт случайный тип кагуне (по 20% из пяти). */
public class ParasiteItem extends Item {
    public ParasiteItem() { super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)); }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.EAT; }
    @Override public int getUseDuration(ItemStack s) { return 32; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer p) {
            KaguneType type = KaguneType.byIndex(level.random.nextInt(KaguneType.values().length));
            PlayerData.setType(p, type);
            PlayerData.setCrawl(p, false);
            Sync.broadcast(p);
            Sync.stats(p);
            // название типа в чате — цветом, подходящим кагуне
            Component name = Component.translatable("kagune.type." + type.id)
                    .withStyle(Style.EMPTY.withColor(type.chatColor).withBold(true));
            p.sendSystemMessage(Component.translatable("message.kagune.got", name).withStyle(ChatFormatting.GRAY));
        }
        if (!(entity instanceof Player pl && pl.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }
}
