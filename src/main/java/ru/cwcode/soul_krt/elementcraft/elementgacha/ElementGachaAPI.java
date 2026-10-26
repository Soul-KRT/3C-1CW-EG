package ru.cwcode.soul_krt.elementcraft.elementgacha;

import lombok.Getter;
import lombok.experimental.UtilityClass;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.AnimationService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.CaseService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeyService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeySqlService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkSqlService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinSqlService;

import java.util.Optional;

@UtilityClass
public class ElementGachaAPI {
    private ElementGacha elementGacha;

    @Getter
    private AnimationService animationService;

    @Getter
    private CaseService caseService;

    @Getter
    private SparkService sparkService;

    @Getter
    private SparkSqlService sparkSqlService;

    @Getter
    private KeyService keyService;

    @Getter
    private KeySqlService keySqlService;

    @Getter
    private SpinService spinService;

    @Getter
    private SpinSqlService spinSqlService;

    public <T> Optional<T> getProvider(Class<T> component) {
        return elementGacha.getDiApplication().get(component);
    }
}
