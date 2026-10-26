package ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor;

import net.kyori.adventure.text.Component;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkService;

public class SparkInfoCommand extends AutowiredExecutor {
    private static SparkService sparkService;

    public void onExecute(String playerName) {
        sparkService.getSparks(playerName).thenAccept(
            coins -> {
                if (coins <= 0) {
                    sender().sendMessage(Component.text("У игрока %s нет искр".formatted(playerName)));
                    return;
                }

                sender().sendMessage(Component.text("Баланс: %s искр".formatted(coins)));
            }
        ).exceptionally(throwable -> {
            System.out.println(throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });;
    }
}
