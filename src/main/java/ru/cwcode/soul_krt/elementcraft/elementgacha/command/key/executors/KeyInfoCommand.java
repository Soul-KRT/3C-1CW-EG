package ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors;

import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeyService;

public class KeyInfoCommand extends AutowiredExecutor {
    private static KeyService keyService;

    public void onExecute(String playerName) {
        keyService.getKeys(playerName).thenAccept(availableKeys -> {
            if (availableKeys.isEmpty()) {
                new PaperMessage("§eУ игрока §6" + playerName + "§e нет ключей").send(sender());
                return;
            }

            new PaperMessage("§aКлючи игрока §2" + playerName).send(sender());

            for (String crateName : availableKeys.keySet()) {
                new PaperMessage("§e- §6" + crateName + "§e: §6" + availableKeys.get(crateName) + "§eшт").send(sender());
            }
        }).exceptionally(throwable -> {
            System.out.println(throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });;
    }
}
