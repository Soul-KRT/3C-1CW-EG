package ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor;

import net.kyori.adventure.text.Component;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkService;

public class SparkTakeCommand extends AutowiredExecutor {
    private static SparkService sparkService;

    public void onExecute(String playerName, Integer amount, String reason) {
        sparkService.takeSparks(playerName, amount, reason).thenAccept(
            isTaken -> {
                if (!isTaken) {
                    sender().sendMessage(Component.text("Не удалось списать искры у игрока %s".formatted(playerName)));
                    return;
                }

                sender().sendMessage(Component.text("Искры успешно списаны!"));
            }
        ).exceptionally(throwable -> {
                System.out.println(throwable.getMessage());
                throwable.printStackTrace();
                return null;
        });
    }
}
