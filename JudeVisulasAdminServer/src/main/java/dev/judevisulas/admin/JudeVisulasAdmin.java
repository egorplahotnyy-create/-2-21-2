package dev.judevisulas.admin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JudeVisulasAdmin implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("judevisulas-admin");

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("jvadmin")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("creative").executes(ctx ->
                    runAsAdmin(ctx.getSource(), "gamemode creative @s", "Creative")))
                .then(CommandManager.literal("survival").executes(ctx ->
                    runAsAdmin(ctx.getSource(), "gamemode survival @s", "Survival")))
                .then(CommandManager.literal("sword").executes(ctx ->
                    runAsAdmin(ctx.getSource(),
                        "give @s minecraft:netherite_sword[minecraft:attribute_modifiers=[{id:\"judevisulas:damage_32000\",type:\"minecraft:attack_damage\",amount:32000.0,operation:\"add_value\",slot:\"mainhand\"}]] 1",
                        "меч +32000 атаки")))
                .then(CommandManager.literal("give")
                    .then(CommandManager.argument("item", StringArgumentType.word())
                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                            .executes(ctx -> {
                                String item = StringArgumentType.getString(ctx, "item");
                                if (!item.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
                                    ctx.getSource().sendError(Text.literal("Используй ID вида minecraft:diamond"));
                                    return 0;
                                }
                                return runAsAdmin(ctx.getSource(),
                                    "give @s " + item + " " + IntegerArgumentType.getInteger(ctx, "count"),
                                    item + " x" + IntegerArgumentType.getInteger(ctx, "count"));
                            }))))
            )
        );
        LOGGER.info("Jude Visulas Admin loaded. Commands require permission level 2 (operator).");
    }

    private static int runAsAdmin(ServerCommandSource source, String command, String action) {
        ServerPlayerEntity player;
        try {
            player = source.getPlayer();
        } catch (Exception exception) {
            source.sendError(Text.literal("Эта команда доступна только игроку."));
            return 0;
        }
        // Permission is checked by the command node. Elevated execution is limited
        // to the requested built-in command and recorded in the server log.
        int result = source.getServer().getCommandManager()
            .executeWithPrefix(source.withLevel(4), command);
        LOGGER.info("Admin action '{}' requested by {} ({})",
            action, player.getName().getString(), player.getUuidAsString());
        return result;
    }
}
