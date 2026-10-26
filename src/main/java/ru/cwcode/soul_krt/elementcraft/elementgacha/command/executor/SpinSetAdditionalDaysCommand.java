package ru.cwcode.soul_krt.elementcraft.elementgacha.command.executor;

import net.kyori.adventure.text.Component;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;

public class SpinSetAdditionalDaysCommand extends AutowiredExecutor {
    private static SpinService spinService;

    public void onExecute(Integer days) {
        spinService.setAdditionalDays(days);
        sender().sendMessage(Component.text("Успешно задано +%sд к круткам".formatted(days)));
    }
}
