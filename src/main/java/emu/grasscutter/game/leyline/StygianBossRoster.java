package emu.grasscutter.game.leyline;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.GameDepot;
import emu.grasscutter.data.excels.MonsterAffixData;
import emu.grasscutter.data.excels.monster.MonsterData;
import java.util.*;
import java.util.stream.Collectors;

public final class StygianBossRoster {

    private StygianBossRoster() {}

    public static int resolve(int baseMonsterId, int difficulty) {
        var variants = GameDepot.getLeyLineChallengeConfig().getMonsterVariants();
        if (variants == null) {
            return baseMonsterId;
        }
        var family = familyOf(baseMonsterId, affixesMatching(variants.getModeToken()));
        if (family.isEmpty()) {
            return baseMonsterId;
        }
        boolean high = difficulty >= variants.getHighDifficultyMinimum();
        var ordered = new ArrayList<>(family);
        if (high) {
            Collections.reverse(ordered);
        }
        var marked =
                affixesMatching(high ? variants.getHighLevelToken() : variants.getLowLevelToken());
        return ordered.stream()
                .filter(monster -> carriesAny(monster, marked))
                .findFirst()
                .orElse(ordered.get(0))
                .getId();
    }

    private static List<MonsterData> familyOf(int baseMonsterId, Set<Integer> markers) {
        var base = GameData.getMonsterDataMap().get(baseMonsterId);
        if (base == null || base.getMonsterName() == null || markers.isEmpty()) {
            return List.of();
        }
        return GameData.getMonsterDataMap().values().stream()
                .filter(monster -> base.getMonsterName().equals(monster.getMonsterName()))
                .filter(monster -> carriesAny(monster, markers))
                .sorted(Comparator.comparingInt(MonsterData::getId))
                .toList();
    }

    private static Set<Integer> affixesMatching(String token) {
        if (token == null || token.isEmpty()) {
            return Set.of();
        }
        return GameData.getMonsterAffixDataMap().values().stream()
                .filter(affix -> affix.getAbilityName() != null)
                .filter(
                        affix ->
                                Arrays.stream(affix.getAbilityName())
                                        .anyMatch(name -> name != null && name.contains(token)))
                .map(MonsterAffixData::getId)
                .collect(Collectors.toSet());
    }

    private static boolean carriesAny(MonsterData monster, Set<Integer> affixes) {
        return monster.getAffix() != null && monster.getAffix().stream().anyMatch(affixes::contains);
    }
}
