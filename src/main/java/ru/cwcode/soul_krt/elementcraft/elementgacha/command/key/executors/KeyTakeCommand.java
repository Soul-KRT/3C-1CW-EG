package ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors;

import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeyService;

public class KeyTakeCommand extends AutowiredExecutor {
    private static KeyService keyService;

    public void onExecute(String playerName, Case caseImpl, Integer amount) {
        keyService.takeKeys(playerName, caseImpl.getKey(), amount).thenAccept(isTaken -> {
            if (!isTaken) {
                new PaperMessage("§cУ игрока §4" + playerName + "§c нет столько ключей от кейса §6" + caseImpl.getKey()).send(sender());
                return;
            }

            new PaperMessage("§2x" + amount + "§a ключей от ящика §6" + caseImpl.getKey() + "§a успешно отняты у игрока §2" + playerName).send(sender());
        }).exceptionally(throwable -> {
            System.out.println(throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });;
    }

    public void onExecute(String playerName, Case caseImpl) {
        onExecute(playerName, caseImpl, 1);
    }
}
