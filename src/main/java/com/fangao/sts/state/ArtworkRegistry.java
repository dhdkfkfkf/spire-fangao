package com.fangao.sts.state;

import com.fangao.sts.cards.artwork.BlueBluePool;
import com.fangao.sts.cards.artwork.RedBluePool;
import com.fangao.sts.cards.artwork.RedRedPool;
import com.fangao.sts.cards.artwork.RedYellowPool;
import com.fangao.sts.cards.artwork.YellowBluePool;
import com.fangao.sts.cards.artwork.YellowYellowPool;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.helpers.CardLibrary;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 24 张著作牌的注册表：ID → 池归属、工厂，以及从 CardLibrary 活实现创建副本。 */
public final class ArtworkRegistry {

    private static final Map<String, ArtworkPool> POOL_BY_ID = new LinkedHashMap<>();
    private static final Map<ArtworkPool, List<String>> IDS_BY_POOL = new EnumMap<>(ArtworkPool.class);
    private static final Map<String, Supplier<AbstractCard>> FACTORIES = new LinkedHashMap<>();

    static {
        for (ArtworkPool p : ArtworkPool.values()) {
            IDS_BY_POOL.put(p, new ArrayList<String>());
        }

        String[] redRed = {
                RedRedPool.Sunflowers.ID,
                RedRedPool.WheatfieldWithCrows.ID,
                RedRedPool.TheSower.ID,
                RedRedPool.SkullWithCigarette.ID,
        };
        reg(ArtworkPool.RED_RED, redRed[0], RedRedPool.Sunflowers::new);
        reg(ArtworkPool.RED_RED, redRed[1], RedRedPool.WheatfieldWithCrows::new);
        reg(ArtworkPool.RED_RED, redRed[2], RedRedPool.TheSower::new);
        reg(ArtworkPool.RED_RED, redRed[3], RedRedPool.SkullWithCigarette::new);

        reg(ArtworkPool.YELLOW_YELLOW, YellowYellowPool.ReaperInWheatfield.ID, YellowYellowPool.ReaperInWheatfield::new);
        reg(ArtworkPool.YELLOW_YELLOW, YellowYellowPool.TheYellowHouse.ID, YellowYellowPool.TheYellowHouse::new);
        reg(ArtworkPool.YELLOW_YELLOW, YellowYellowPool.SunflowersInVase.ID, YellowYellowPool.SunflowersInVase::new);
        reg(ArtworkPool.YELLOW_YELLOW, YellowYellowPool.TheMulberryTree.ID, YellowYellowPool.TheMulberryTree::new);

        reg(ArtworkPool.BLUE_BLUE, BlueBluePool.TheStarryNight.ID, BlueBluePool.TheStarryNight::new);
        reg(ArtworkPool.BLUE_BLUE, BlueBluePool.Irises.ID, BlueBluePool.Irises::new);
        reg(ArtworkPool.BLUE_BLUE, BlueBluePool.AlmondBlossom.ID, BlueBluePool.AlmondBlossom::new);
        reg(ArtworkPool.BLUE_BLUE, BlueBluePool.EternalGate.ID, BlueBluePool.EternalGate::new);

        reg(ArtworkPool.RED_YELLOW, RedYellowPool.NightCafe.ID, RedYellowPool.NightCafe::new);
        reg(ArtworkPool.RED_YELLOW, RedYellowPool.RedVineyard.ID, RedYellowPool.RedVineyard::new);
        reg(ArtworkPool.RED_YELLOW, RedYellowPool.ThePotatoEaters.ID, RedYellowPool.ThePotatoEaters::new);
        reg(ArtworkPool.RED_YELLOW, RedYellowPool.PortraitOfDrGachet.ID, RedYellowPool.PortraitOfDrGachet::new);

        reg(ArtworkPool.YELLOW_BLUE, YellowBluePool.StarryNightOverRhone.ID, YellowBluePool.StarryNightOverRhone::new);
        reg(ArtworkPool.YELLOW_BLUE, YellowBluePool.BedroomInArles.ID, YellowBluePool.BedroomInArles::new);
        reg(ArtworkPool.YELLOW_BLUE, YellowBluePool.OliveTrees.ID, YellowBluePool.OliveTrees::new);
        reg(ArtworkPool.YELLOW_BLUE, YellowBluePool.Cypresses.ID, YellowBluePool.Cypresses::new);

        reg(ArtworkPool.RED_BLUE, RedBluePool.SelfPortrait.ID, RedBluePool.SelfPortrait::new);
        reg(ArtworkPool.RED_BLUE, RedBluePool.SelfPortraitBandagedEar.ID, RedBluePool.SelfPortraitBandagedEar::new);
        reg(ArtworkPool.RED_BLUE, RedBluePool.CafeTerraceAtNight.ID, RedBluePool.CafeTerraceAtNight::new);
        reg(ArtworkPool.RED_BLUE, RedBluePool.WheatfieldUnderThunderclouds.ID, RedBluePool.WheatfieldUnderThunderclouds::new);
    }

    private ArtworkRegistry() {
    }

    private static void reg(ArtworkPool pool, String id, Supplier<AbstractCard> factory) {
        POOL_BY_ID.put(id, pool);
        IDS_BY_POOL.get(pool).add(id);
        FACTORIES.put(id, factory);
    }

    public static List<String> ids(ArtworkPool pool) {
        return IDS_BY_POOL.get(pool);
    }

    public static ArtworkPool poolOf(String id) {
        return POOL_BY_ID.get(id);
    }

    public static boolean isArtwork(String id) {
        return POOL_BY_ID.containsKey(id);
    }

    /** 全部 24 个新实例，供 receiveEditCards 注册。 */
    public static List<AbstractCard> createAll() {
        List<AbstractCard> list = new ArrayList<>();
        for (Supplier<AbstractCard> f : FACTORIES.values()) {
            list.add(f.get());
        }
        return list;
    }

    /** 从 CardLibrary 活实现创建副本（保留实例状态，优先 makeCopy）；可附带升级。 */
    public static AbstractCard createCopy(String id, boolean upgraded) {
        AbstractCard base = CardLibrary.getCard(id);
        if (base == null) {
            Supplier<AbstractCard> f = FACTORIES.get(id);
            if (f == null) {
                return null;
            }
            base = f.get();
        }
        AbstractCard copy = base.makeCopy();
        if (upgraded && copy.canUpgrade()) {
            copy.upgrade();
        }
        copy.setCostForTurn(0);
        return copy;
    }
}
