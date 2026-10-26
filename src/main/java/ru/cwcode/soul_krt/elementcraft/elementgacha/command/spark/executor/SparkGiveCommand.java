package ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor;

import net.kyori.adventure.text.Component;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.Messages;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkService;
import ru.cwcode.tkach.locale.Placeholder;

public class SparkGiveCommand extends AutowiredExecutor {
    private static SparkService sparkService;
    private static Messages messages;

    public void onExecute(String playerName, Integer amount, String reason) {
        sparkService.giveSparks(playerName, amount, reason).thenAccept(
            isGived -> {
                if (!isGived) {
                    sender().sendMessage(Component.text("Не удалось выдать искры игроку %s".formatted(playerName)));
                    return;
                }

                messages.you_received_sparks.send(playerName, Placeholder.add("sparks", amount));

                sender().sendMessage(Component.text("Искры успешно выданы!"));
            }
        ).exceptionally(throwable -> {
            System.out.println(throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
        ;
    }
}
