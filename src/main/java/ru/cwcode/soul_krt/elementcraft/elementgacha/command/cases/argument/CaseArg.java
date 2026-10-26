package ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.argument;

import ru.cwcode.commands.Argument;
import ru.cwcode.commands.api.Sender;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;

import java.util.Collection;

public class CaseArg extends Argument {
    private static CaseRepository caseRepository;

    @Override
    public boolean valid(String raw) {
        return caseRepository.get(raw).isPresent();
    }

    @Override
    public Collection<String> completions(Sender sender) {
        return caseRepository.keys();
    }

    @Override
    public Case map() {
        return caseRepository.get(raw).orElseThrow();
    }

    @Override
    public String argumentName() {
        return "кейс";
    }
}
