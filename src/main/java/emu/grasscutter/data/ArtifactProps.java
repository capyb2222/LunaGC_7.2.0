package emu.grasscutter.data;

import emu.grasscutter.data.excels.ItemData;
import emu.grasscutter.data.excels.reliquary.*;
import emu.grasscutter.game.inventory.*;
import emu.grasscutter.game.props.FightProperty;
import it.unimi.dsi.fastutil.ints.*;
import java.util.*;

public final class ArtifactProps {
    private static final int BEST_TIER = 4;

    private static final int LEVELS_PER_RANK = 4;

    private static final String TIER_SEPARATOR = "_";

    private static final Int2IntMap STANDARD_AFFIX_DEPOT = new Int2IntOpenHashMap();

    private ArtifactProps() {}

    public static int mainPropId(ItemData piece, FightProperty prop) throws IllegalArgumentException {
        if (prop != FightProperty.FIGHT_PROP_NONE) {
            for (ReliquaryMainPropData data : GameDepot.getRelicMainPropList(piece.getMainPropDepotId())) {
                if (data.getFightProp() == prop) return data.getId();
            }
        }
        throw new IllegalArgumentException();
    }

    public static List<Integer> affixIdsWeakestFirst(ItemData piece, FightProperty prop)
            throws IllegalArgumentException {
        if (prop == FightProperty.FIGHT_PROP_NONE) throw new IllegalArgumentException();

        List<ReliquaryAffixData> tiers = new ArrayList<>();
        for (ReliquaryAffixData data : GameDepot.getRelicAffixList(piece.getAppendPropDepotId())) {
            if (data.getFightProp() == prop) tiers.add(data);
        }
        tiers.sort(
                Comparator.comparingDouble(ReliquaryAffixData::getPropValue)
                        .thenComparingInt(ReliquaryAffixData::getId));

        List<Integer> affixes = new ArrayList<>(tiers.size());
        for (ReliquaryAffixData data : tiers) affixes.add(data.getId());
        return affixes;
    }

    public static int appendPropId(String roll, ItemData piece) throws IllegalArgumentException {
        try {
            return Integer.parseInt(roll);
        } catch (NumberFormatException notAnId) {
            String[] parts = roll.split(TIER_SEPARATOR);
            int tier = parts.length > 1 ? Integer.parseInt(parts[1]) : BEST_TIER;

            List<Integer> affixes =
                    affixIdsWeakestFirst(piece, FightProperty.getPropByShortName(parts[0]));
            if (affixes.isEmpty()) throw new IllegalArgumentException();

            return affixes.get(Math.min(Math.max(0, tier - 1), affixes.size() - 1));
        }
    }

    public static ItemData dropForLevel(int setId, EquipType slot, int level, int startingSubstats) {
        ItemData found = null;
        for (ItemData data : GameData.getItemDataMap().values()) {
            if (data.getSetId() != setId || data.getEquipType() != slot) continue;
            if (data.getAppendPropNum() != startingSubstats) continue;
            if (data.getRankLevel() * LEVELS_PER_RANK < level) continue;
            if (data.getAppendPropDepotId() != standardAffixDepot(data.getRankLevel())) continue;
            if (found == null
                    || data.getRankLevel() > found.getRankLevel()
                    || (data.getRankLevel() == found.getRankLevel() && data.getId() < found.getId())) {
                found = data;
            }
        }
        return found;
    }

    private static synchronized int standardAffixDepot(int rankLevel) {
        int cached = STANDARD_AFFIX_DEPOT.get(rankLevel);
        if (cached != 0) return cached;

        var counts = new Int2IntOpenHashMap();
        for (ItemData data : GameData.getItemDataMap().values()) {
            if (data.getItemType() != ItemType.ITEM_RELIQUARY || data.getRankLevel() != rankLevel) continue;
            counts.mergeInt(data.getAppendPropDepotId(), 1, Integer::sum);
        }

        int depot = 0;
        int most = 0;
        for (var count : counts.int2IntEntrySet()) {
            if (count.getIntValue() > most) {
                most = count.getIntValue();
                depot = count.getIntKey();
            }
        }

        STANDARD_AFFIX_DEPOT.put(rankLevel, depot);
        return depot;
    }
}
