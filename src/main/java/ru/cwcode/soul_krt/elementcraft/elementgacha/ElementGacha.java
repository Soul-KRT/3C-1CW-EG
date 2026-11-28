package ru.cwcode.soul_krt.elementcraft.elementgacha;

import org.bukkit.Bukkit;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.RewardIntegration;
import ru.cwcode.commands.ArgumentSet;
import ru.cwcode.commands.Command;
import ru.cwcode.commands.arguments.basic.IntegerArg;
import ru.cwcode.commands.arguments.spaced.SpacedStringArg;
import ru.cwcode.commands.paperplatform.argument.PlayerArg;
import ru.cwcode.commands.paperplatform.argument.location.LocationArg;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.animation.executor.AnimationBombSetCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.argument.CaseArg;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.executor.CaseLocationAddCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.executor.CaseLocationListCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.executor.CaseLocationRemoveCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.executor.SpinSetAdditionalDaysCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.executor.TeleportCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors.KeyGiveCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors.KeyInfoCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.key.executors.KeyTakeCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor.SparkGiveCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor.SparkInfoCommand;
import ru.cwcode.soul_krt.elementcraft.elementgacha.command.spark.executor.SparkTakeCommand;
import ru.cwcode.tkach.locale.paper.modern.MiniLocaleNew;
import ru.cwcode.tkach.locale.platform.MiniLocale;
import ru.cwcode.tkach.minedi.extension.paper.PaperPlatform;
import ru.cwcode.tkach.refreshmenu.MenuManager;
import ru.cwcode.tkach.refreshmenu.RefreshMenu;

public final class ElementGacha extends PaperPlatform {

    @Override
    public void configureDiApplication(ru.cwcode.tkach.minedi.DiApplication application) {
        super.configureDiApplication(application);
        application.excludePackageFromAutoScan(getClass().getPackageName() + ".integration.korra");
    }

    @Override
    public void onLoad() {
        MiniLocale.setInstance(new MiniLocaleNew());
        super.onLoad();
    }

    @Override
    public void onEnable() {
        diApplication.getContainer().registerSingleton(RefreshMenu.getManager(this), MenuManager.class);
        RewardIntegration.initialize(this);

        super.onEnable();
        RewardIntegration.registerEconomy(this);

        new Command("elementgacha", "$")
            .subCommands(
                new Command("admin", "$elementgacha.admin")
                    .subCommands(
                        paperReload(),
                        new Command("teleport")
                            .arguments(
                                new ArgumentSet(
                                    new TeleportCommand(),
                                    LocationArg.xyzw
                                )
                            ),
                        new Command("spin-set-additional-days")
                            .arguments(
                                new ArgumentSet(
                                    new SpinSetAdditionalDaysCommand(),
                                    new IntegerArg("+дней").setMin(0)
                                )
                            ),
                        new Command("spark")
                            .subCommands(
                                new Command("info")
                                    .arguments(
                                        new ArgumentSet(
                                            new SparkInfoCommand(),
                                            new PlayerArg()
                                        )
                                    ),
                                new Command("give")
                                    .arguments(
                                        new ArgumentSet(
                                            new SparkGiveCommand(),
                                            new PlayerArg(),
                                            new IntegerArg("кол-во").setMin(1),
                                            new SpacedStringArg("reason")
                                        )
                                    ),
                                new Command("take")
                                    .arguments(
                                        new ArgumentSet(
                                            new SparkTakeCommand(),
                                            new PlayerArg(),
                                            new IntegerArg("кол-во").setMin(1),
                                            new SpacedStringArg("reason")
                                        )
                                    )
                            ),
                        new Command("key")
                            .subCommands(
                                new Command("give")
                                    .arguments(
                                        new ArgumentSet(
                                            new KeyGiveCommand(),
                                            new PlayerArg(),
                                            new CaseArg(),
                                            new IntegerArg("кол-во").setMin(1).optional()
                                        )
                                    ),
                                new Command("info")
                                    .arguments(
                                        new ArgumentSet(
                                            new KeyInfoCommand(),
                                            new PlayerArg()
                                        )
                                    ),
                                new Command("take")
                                    .arguments(
                                        new ArgumentSet(
                                            new KeyTakeCommand(),
                                            new PlayerArg(),
                                            new CaseArg(),
                                            new IntegerArg("кол-во").setMin(1).optional()
                                        )
                                    )
                            ),
                        new Command("case")
                            .subCommands(
                                new Command("location")
                                    .subCommands(
                                        new Command("list")
                                            .arguments(
                                                new ArgumentSet(
                                                    new CaseLocationListCommand(),
                                                    new CaseArg()
                                                )
                                            ),
                                        new Command("add")
                                            .arguments(
                                                new ArgumentSet(
                                                    new CaseLocationAddCommand(),
                                                    new CaseArg()
                                                )
                                            ),
                                        new Command("remove", new CaseLocationRemoveCommand())
                                    )
                            ),
                        new Command("animation")
                            .subCommands(
                                new Command("bomb")
                                    .subCommands(
                                        new Command("set", new AnimationBombSetCommand())
                                    )
                            )
                    )
            )
            .register();
    }

    @Override
    public void onDisable() {
        if (diApplication != null) {
            diApplication.get(ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService.class)
                .ifPresent(ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService::shutdown);
        }
        RewardIntegration.clear();
        super.onDisable();
    }
}
