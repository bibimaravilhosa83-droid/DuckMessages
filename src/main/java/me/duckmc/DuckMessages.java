package me.duckmc;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.command.SimpleCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.UUID;
import java.util.Map;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

@Plugin(
    id = "duckmessages",
    name = "DuckMessages",
    version = "1.0.0"
)
public class DuckMessages {

    private final ProxyServer server;

    private final Map<UUID, UUID> lastMessages =
        new ConcurrentHashMap<>();

    @Inject
    public DuckMessages(ProxyServer server) {
        this.server = server;
    }

    @Subscribe
    public void onInit(ProxyInitializeEvent event) {
        registerTell();
        registerReply();

        server.getConsoleCommandSource().sendMessage(
            Component.text(
                "[DuckMessages] Plugin iniciado!",
                NamedTextColor.GREEN
            )
        );
    }

    private void registerTell() {

        var meta = server.getCommandManager()
            .metaBuilder("tell")
            .aliases("msg")
            .plugin(this)
            .build();

        server.getCommandManager().register(meta,
            (SimpleCommand) invocation -> {

                if (!(invocation.source() instanceof Player sender)) return;

                String[] args = invocation.arguments();

                if (args.length < 2) {
                    sender.sendMessage(Component.text(
                        "Use: /tell <jogador> <mensagem>",
                        NamedTextColor.RED
                    ));
                    return;
                }

                var optionalTarget = server.getPlayer(args[0]);

                if (optionalTarget.isEmpty()) {
                    sender.sendMessage(Component.text(
                        "Jogador offline ou não encontrado!",
                        NamedTextColor.RED
                    ));
                    return;
                }

                Player target = optionalTarget.get();

                if (target.getUniqueId().equals(sender.getUniqueId())) {
                    sender.sendMessage(Component.text(
                        "Você não pode enviar mensagem para si mesmo!",
                        NamedTextColor.RED
                    ));
                    return;
                }

                String message = String.join(
                    " ",
                    Arrays.copyOfRange(args, 1, args.length)
                );

                sendPrivateMessage(sender, target, message);
            }
        );
    }

    private void registerReply() {

        var meta = server.getCommandManager()
            .metaBuilder("r")
            .aliases("reply")
            .plugin(this)
            .build();

        server.getCommandManager().register(meta,
            (SimpleCommand) invocation -> {

                if (!(invocation.source() instanceof Player sender)) return;

                String[] args = invocation.arguments();

                if (args.length == 0) {
                    sender.sendMessage(Component.text(
                        "Use: /r <mensagem>",
                        NamedTextColor.RED
                    ));
                    return;
                }

                UUID targetId = lastMessages.get(sender.getUniqueId());

                if (targetId == null) {
                    sender.sendMessage(Component.text(
                        "Você não tem ninguém para responder!",
                        NamedTextColor.RED
                    ));
                    return;
                }

                var optionalTarget = server.getPlayer(targetId);

                if (optionalTarget.isEmpty()) {
                    sender.sendMessage(Component.text(
                        "Jogador offline!",
                        NamedTextColor.RED
                    ));
                    return;
                }

                String message = String.join(" ", args);

                sendPrivateMessage(
                    sender,
                    optionalTarget.get(),
                    message
                );
            }
        );
    }

    private void sendPrivateMessage(
        Player sender,
        Player target,
        String message
    ) {

        target.sendMessage(Component.text()
            .append(Component.text("[De ", NamedTextColor.GRAY))
            .append(Component.text(sender.getUsername(), NamedTextColor.AQUA))
            .append(Component.text("] ", NamedTextColor.GRAY))
            .append(Component.text(message, NamedTextColor.WHITE))
            .build());

        sender.sendMessage(Component.text()
            .append(Component.text("[Para ", NamedTextColor.GRAY))
            .append(Component.text(target.getUsername(), NamedTextColor.AQUA))
            .append(Component.text("] ", NamedTextColor.GRAY))
            .append(Component.text(message, NamedTextColor.WHITE))
            .build());

        lastMessages.put(sender.getUniqueId(), target.getUniqueId());
        lastMessages.put(target.getUniqueId(), sender.getUniqueId());

        sendSocialSpy(sender, target, message);
    }

    private void sendSocialSpy(
        Player sender,
        Player target,
        String message
    ) {

        for (Player staff : server.getAllPlayers()) {

            if (!staff.hasPermission("duckmessages.seetell")) continue;

            if (staff.getUniqueId().equals(sender.getUniqueId())
                || staff.getUniqueId().equals(target.getUniqueId())) {
                continue;
            }

            staff.sendMessage(Component.text()
                .append(Component.text("[SocialSpy] ", NamedTextColor.GOLD))
                .append(Component.text(sender.getUsername(), NamedTextColor.AQUA))
                .append(Component.text(" -> ", NamedTextColor.GRAY))
                .append(Component.text(target.getUsername(), NamedTextColor.AQUA))
                .append(Component.text(": ", NamedTextColor.GRAY))
                .append(Component.text(message, NamedTextColor.WHITE))
                .build());
        }
    }
                    }
