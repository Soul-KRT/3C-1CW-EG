package ru.cwcode.soul_krt.elementcraft.elementgacha.config;

import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.MessageArr;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;

@Config(path = "config/messages")
public class Messages extends ReloadableYmlConfig {
    public Message no_sparks = new Message("Чтобы покрутить, нужно <sparks> искр");

    public Message database_error = new Message("Не удалось завершить открытие. Сообщите администратору время и название кейса.");

    public Message no_keys = new Message("Чтобы покрутить, нужен ключ");

    public Message no_available_rewards = new Message("Наград осталось в кейсе: <count>");

    public Message many_legendary_rewards = new Message("Осталось много редких наград! Открывайте по 1");

    public Message case_empty = new Message("Кейс пуст");

    public Message you_received_key = new Message("Вы получили x<amount> ключей от кейса <case>");

    public Message you_received_sparks = new Message("Вы получили искры в количестве <sparks>");

    public MessageArr repeat_compensation = new MessageArr("", "Это повторка! Компенсация <compensation> элементов");

    private Messages() {
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
