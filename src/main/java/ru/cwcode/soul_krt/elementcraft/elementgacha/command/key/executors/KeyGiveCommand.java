package ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors;

import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.Messages;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeyService;
import ru.cwcode.tkach.locale.Placeholder;

public class KeyGiveCommand extends AutowiredExecutor {
    private static KeyService keyService;
    private static Messages messages;

    public void onExecute(String playerName, Case caseImpl, Integer amount) {
        keyService.giveKeys(playerName, caseImpl.getKey(), amount).thenAccept(isGaven -> {
            if (!isGaven) {
                new PaperMessage("§cНе удалось выдать ключи от кейса §6" + caseImpl.getKey() + "§c игроку §4" + playerName).send(sender());
                return;
            }

            messages.you_received_key.send(playerName, Placeholder.add("case", caseImpl.getKey()).add("amount", amount));

            new PaperMessage("§2x" + amount + "§a ключей от ящика §6" + caseImpl.getKey() + "§a успешно выданы игроку §2" + playerName).send(sender());
        }).exceptionally(throwable -> {
            System.out.println(throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }

    public void onExecute(String playerName, Case caseImpl) {
        onExecute(playerName, caseImpl, 1);
    }
}
