package com.fangao.sts.state;

import com.fangao.sts.characters.Vincent;
import com.fangao.sts.ui.FangaoToast;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.CardStrings;

import java.util.ArrayList;
import java.util.List;

/**
 * 著作牌获取服务（参考 FGO 宝具牌：不靠概率、不走普通卡牌奖励池）：
 * - 休息处「收录名画」：三选一收录；
 * - 收录时若对应池已满 3 张，转交 ArtworkReplacementHandler 走第四张替换流程。
 */
public final class ArtworkRewards {

    private ArtworkRewards() {
    }

    public static void resetForBattle() {
        // 无战斗内持久标记，保留接口供 resetForBattle 调用。
    }

    /** 随机抽取至多 count 张尚未收录的著作牌（允许来自已满池，以便触发替换）。 */
    public static List<String> rollChoices(int count) {
        List<String> pool = new ArrayList<>();
        for (ArtworkPool p : ArtworkPool.values()) {
            for (String id : ArtworkRegistry.ids(p)) {
                if (!ArtworkCollection.contains(p, id)) {
                    pool.add(id);
                }
            }
        }
        List<String> result = new ArrayList<>();
        while (!pool.isEmpty() && result.size() < count) {
            int idx = AbstractDungeon.cardRandomRng.random(pool.size() - 1);
            result.add(pool.remove(idx));
        }
        return result;
    }

    /** 玩家选定/获得一张著作牌：未满直接收录；已满转替换流程。 */
    public static void acquireFromReward(String cardId, boolean upgraded) {
        ArtworkPool pool = ArtworkRegistry.poolOf(cardId);
        if (pool == null) {
            return;
        }
        if (ArtworkCollection.contains(pool, cardId)) {
            FangaoToast.show(String.format(FangaoText.get(42, "已收录《%s》"), nameOf(cardId)));
            return;
        }
        if (!ArtworkCollection.isFull(pool)) {
            ArtworkCollection.add(pool, cardId, upgraded);
            FangaoToast.show(String.format(FangaoText.get(21, "收录著作牌：《%s》"), nameOf(cardId)));
        } else {
            ArtworkReplacementHandler.schedule(pool, cardId, upgraded);
        }
    }

    public static String nameOf(String cardId) {
        CardStrings cs = CardCrawlGame.languagePack.getCardStrings(cardId);
        return (cs != null && cs.NAME != null) ? cs.NAME : cardId;
    }
}
