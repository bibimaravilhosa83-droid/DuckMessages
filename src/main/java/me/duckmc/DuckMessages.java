package me.duckmc;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.SimpleCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

@Plugin(
    id = "duckmessages",
    name = "DuckMessages",
    version = "1.2.0"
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
    public void onProxyInitialization(ProxyInitializeEvent event) {

        CommandManager manager = server.getCommandManager();

        CommandMeta tellMeta = manager.metaBuilder("tell")
                .aliases("msg")
                .plugin(this)
                .build();

        manager.register(tellMeta, new TellCommand());

        CommandMeta replyMeta = manager.metaBuilder("r")
                .aliases("reply")
                .plugin(this)
                .build();

        manager.register(replyMeta, new ReplyCommand());

        server.getConsoleCommandSource().sendMessage(
                Component.text("[DuckMessages] carregado!")
                        .color(NamedTextColor.GREEN)
        );
    }

    private void sendMessage(
            Player sender,
            Player target,
            String message
    ) {

        if (sender.getUniqueId().equals(target.getUniqueId())) {
            sender.sendMessage(
                    Component.text("Você não pode enviar mensagem para si mesmo.")
                            .color(NamedTextColor.RED)
            );
            return;
        }

        lastMessages.put(sender.getUniqueId(), target.getUniqueId());
        lastMessages.put(target.getUniqueId(), sender.getUniqueId());

        sender.sendMessage(
                Component.text("[Para " + target.getUsername() + "] ")
                        .color(NamedTextColor.LIGHT_PURPLE)
                        .append(Component.text(message)
                                .color(NamedTextColor.WHITE))
        );

        target.sendMessage(
                Component.text("[De " + sender.getUsername() + "] ")
                        .color(NamedTextColor.LIGHT_PURPLE)
                        .append(Component.text(message)
                                .color(NamedTextColor.WHITE))
        );

        // SocialSpy
        for (Player staff : server.getAllPlayers()) {

            if (staff.getUniqueId().equals(sender.getUniqueId())
                    || staff.getUniqueId().equals(target.getUniqueId())) {
                continue;
            }

            if (staff.hasPermission("duckmessages.seetell")) {

                staff.sendMessage(
                        Component.text("[SocialSpy] ")
                                .color(NamedTextColor.GOLD)
                        .append(Component.text(sender.getUsername())
                                .color(NamedTextColor.YELLOW))
                        .append(Component.text(" -> ")
                                .color(NamedTextColor.GRAY))
                        .append(Component.text(target.getUsername())
                                .color(NamedTextColor.YELLOW))
                        .append(Component.text(": " + message)
                                .color(NamedTextColor.WHITE))
                );
            }
        }
    }

    // /tell e /msg
    private class TellCommand implements SimpleCommand {

        @Override
        public void execute(SimpleCommand.Invocation invocation) {

            if (!(invocation.source() instanceof Player sender)) {
                invocation.source().sendMessage(
                        Component.text("Apenas jogadores podem usar este comando.")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            String[] args = invocation.arguments();

            if (args.length < 2) {
                sender.sendMessage(
                        Component.text("Use: /tell <jogador> <mensagem>")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            Player target = server.getPlayer(args[0]).orElse(null);

            if (target == null) {
                sender.sendMessage(
                        Component.text("Jogador não encontrado na rede.")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            String message = String.join(
                    " ",
                    Arrays.copyOfRange(args, 1, args.length)
            );

            sendMessage(sender, target, message);
        }

        // Autocomplete TAB
        @Override
        public List<String> suggest(SimpleCommand.Invocation invocation) {

            String[] args = invocation.arguments();

            if (args.length <= 1) {

                String input = args.length == 0
                        ? ""
                        : args[0].toLowerCase();

                return server.getAllPlayers().stream()
                        .map(Player::getUsername)
                        .filter(name -> name.toLowerCase().startsWith(input))
                        .sorted()
                        .toList();
            }

            return List.of();
        }
    }

    // /r e /reply
    private class ReplyCommand implements SimpleCommand {

        @Override
        public void execute(SimpleCommand.Invocation invocation) {

            if (!(invocation.source() instanceof Player sender)) {
                invocation.source().sendMessage(
                        Component.text("Apenas jogadores podem usar este comando.")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            String[] args = invocation.arguments();

            if (args.length < 1) {
                sender.sendMessage(
                        Component.text("Use: /r <mensagem>")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            UUID targetId = lastMessages.get(sender.getUniqueId());

            if (targetId == null) {
                sender.sendMessage(
                        Component.text("Você ainda não recebeu mensagens.")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            Player target = server.getPlayer(targetId).orElse(null);

            if (target == null) {
                sender.sendMessage(
                        Component.text("Este jogador não está mais online.")
                                .color(NamedTextColor.RED)
                );
                return;
            }

            String message = String.join(" ", args);

            sendMessage(sender, target, message);
        }

        @Override
        public List<String> suggest(SimpleCommand.Invocation invocation) {
            return List.of();
        }
    }
}
