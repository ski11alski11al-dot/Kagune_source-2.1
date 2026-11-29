package dev.kagune.server;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.kagune.KaguneMod;
import dev.kagune.common.KaguneType;
import dev.kagune.common.PlayerData;
import dev.kagune.net.Sync;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * /kagune type <игроки> <rinkaku|ukaku|koukaku|noro|centipede|none>
 * /kagune points <игроки> add|set <число>
 * /kagune reset <игроки>      (сбрасывает очки, счётчик убийств и улучшения)
 * Нужны права оператора (уровень 2).
 */
@Mod.EventBusSubscriber(modid = KaguneMod.MODID)
public class KaguneCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        List<String> types = new ArrayList<>();
        for (KaguneType t : KaguneType.values()) types.add(t.id);
        types.add("none");

        e.getDispatcher().register(Commands.literal("kagune").requires(s -> s.hasPermission(2))
                .then(Commands.literal("type").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(types, b))
                                .executes(c -> setType(c, StringArgumentType.getString(c, "type"))))))
                .then(Commands.literal("points").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(-100000, 100000))
                                .executes(c -> points(c, IntegerArgumentType.getInteger(c, "amount"), false))))
                        .then(Commands.literal("set").then(Commands.argument("amount", IntegerArgumentType.integer(0, 100000))
                                .executes(c -> points(c, IntegerArgumentType.getInteger(c, "amount"), true))))))
                .then(Commands.literal("reset").then(Commands.argument("targets", EntityArgument.players())
                        .executes(KaguneCommand::reset))));
    }

    private static int setType(CommandContext<CommandSourceStack> c, String id) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        KaguneType type = null;
        for (KaguneType t : KaguneType.values()) if (t.id.equals(id)) type = t;
        if (type == null && !id.equals("none")) {
            c.getSource().sendFailure(Component.translatable("commands.kagune.unknown", id));
            return 0;
        }
        for (ServerPlayer p : targets) {
            if (type == null) PlayerData.clearType(p); else { PlayerData.setType(p, type); PlayerData.setCrawl(p, false); }
            Sync.SURFACE.remove(p.getUUID());
            Sync.broadcast(p);
            Sync.stats(p);
            Component name = type == null ? Component.translatable("commands.kagune.none")
                    : Component.translatable("kagune.type." + type.id).withStyle(Style.EMPTY.withColor(type.chatColor).withBold(true));
            p.sendSystemMessage(Component.translatable("message.kagune.got", name));
        }
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.kagune.done", n), true);
        return n;
    }

    private static int points(CommandContext<CommandSourceStack> c, int amount, boolean set) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : targets) {
            PlayerData.setPoints(p, set ? amount : PlayerData.getPoints(p) + amount);
            Sync.stats(p);
            p.sendSystemMessage(Component.translatable("commands.kagune.points", PlayerData.getPoints(p)));
        }
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.kagune.done", n), true);
        return n;
    }

    private static int reset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : targets) {
            PlayerData.setPoints(p, 0);
            PlayerData.setKills(p, 0);
            for (int i = 0; i < 4; i++) PlayerData.setLevel(p, i, 0);
            Sync.stats(p);
        }
        final int n = targets.size();
        c.getSource().sendSuccess(() -> Component.translatable("commands.kagune.done", n), true);
        return n;
    }
}
