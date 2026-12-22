package com.fangao.sts.compat;

import com.fangao.sts.actions.PaletteAction;
import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.cards.derived.SketchDraft;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.state.ArtworkCollection;
import com.fangao.sts.state.ArtworkPool;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 给 spire-pilot（求解器）使用的稳定反射入口。
 *
 * <p>只提供只读状态查询与调色盘的同步结算；所有方法都可以通过反射调用，
 * 不要求求解器编译期依赖本 Mod。调色盘结算与游戏内 {@link PaletteAction} 保持同样的
 * 牌堆/手牌/能力触发顺序，但直接写牌堆数据，不依赖 {@code ShowCardAndAddToHandEffect}
 * 这类需要在渲染循环中推进的特效，便于在沙盒中同步执行。
 */
public final class PilotBridge {

    private PilotBridge() {
    }

    /** 当前玩家是否为梵高。 */
    public static boolean isVincentPlayer() {
        return AbstractDungeon.player instanceof Vincent;
    }

    /** 当前基准号数 X。 */
    public static int x() {
        return VincentState.getX();
    }

    /** 当前失控计数。 */
    public static int broken() {
        return VincentState.getBroken();
    }

    /** 是否处于狂热。 */
    public static boolean frenzy() {
        return VincentState.isFrenzy();
    }

    /** 当前进入狂热的失控阈值（基础 3，受《燃点阈值》影响为 4/5）。 */
    public static int threshold() {
        return VincentState.getFrenzyThreshold();
    }

    /** 调色盘本次需要的材料牌数量（1 或 2）。 */
    public static int paletteRequired() {
        return VincentState.getPaletteRequired();
    }

    /** 卡牌当前号数；非号数牌返回 0。 */
    public static int cardNumber(AbstractCard card) {
        return PaletteAction.numberOf(card);
    }

    /** 卡牌当前色相：1 红 / 2 黄 / 3 蓝 / 0 无。 */
    public static int cardHue(AbstractCard card) {
        return PaletteAction.hueOf(card);
    }

    /**
     * 狂热调色进入的著作池有 2~3 张收藏时，返回全部候选著作牌 cardId；
     * 非狂热、材料不合法、或池内 0/1 张时返回空列表。
     */
    public static List<String> paletteChoices(List<AbstractCard> materials) {
        AbstractPlayer p = AbstractDungeon.player;
        if (!(p instanceof Vincent) || !VincentState.isFrenzy()) {
            return Collections.emptyList();
        }
        if (!validMaterials(p, materials)) {
            return Collections.emptyList();
        }
        ArtworkPool pool = poolOf(materials);
        if (pool == null) {
            return Collections.emptyList();
        }
        List<ArtworkCollection.Entry> collected = ArtworkCollection.get(pool);
        if (collected.size() < 2) {
            return Collections.emptyList();
        }
        List<String> ids = new ArrayList<>();
        for (ArtworkCollection.Entry e : collected) {
            ids.add(e.cardId);
        }
        return ids;
    }

    /**
     * 同步执行一次调色盘。materials 必须是当前手牌中、数量等于 {@link #paletteRequired()}
     * 的合法材料牌；狂热池 2~3 选一时 chosenArtworkId 必须为 {@link #paletteChoices(List)}
     * 返回的某个 cardId，否则返回 false 且不修改任何状态。
     *
     * @return 是否成功执行
     */
    public static boolean usePalette(List<AbstractCard> materials, String chosenArtworkId) {
        AbstractPlayer p = AbstractDungeon.player;
        if (!(p instanceof Vincent) || p.hand == null || AbstractDungeon.actionManager == null) {
            return false;
        }
        boolean frenzyMode = VincentState.isFrenzy();
        if (!validMaterials(p, materials)) {
            return false;
        }

        // 狂热多选校验必须先于任何状态修改，避免失败时消耗材料/增益。
        ArtworkPool pool = null;
        ArtworkCollection.Entry chosenEntry = null;
        if (frenzyMode) {
            pool = poolOf(materials);
            if (pool != null) {
                List<ArtworkCollection.Entry> collected = ArtworkCollection.get(pool);
                if (collected.size() >= 2) {
                    if (chosenArtworkId == null) {
                        return false;
                    }
                    for (ArtworkCollection.Entry e : collected) {
                        if (e.cardId.equals(chosenArtworkId)) {
                            chosenEntry = e;
                            break;
                        }
                    }
                    if (chosenEntry == null) {
                        return false;
                    }
                } else if (collected.size() == 1) {
                    chosenEntry = collected.get(0);
                }
            }
        }

        if (VincentBuffs.nextPaletteSingle) {
            VincentBuffs.nextPaletteSingle = false;
        }

        List<AbstractCard> chosen = new ArrayList<>(materials);
        // 与 PaletteAction 的「暂时移出非材料牌 -> 确认后 restoreExcluded」保持相同手牌顺序：
        // 非材料牌最终位于手牌上方，材料牌结算后移除。
        restoreExcludedBeforeResolve(p, chosen);
        int pigmentDraw = 0;
        if (frenzyMode) {
            for (AbstractCard c : chosen) {
                p.hand.moveToExhaustPile(c);
            }
            p.hand.refreshHandLayout();
            if (pool != null && chosenEntry != null) {
                boolean upgradeResult = PaletteAction.shouldUpgradeResult(chosen);
                AbstractCard copy = ArtworkRegistry.createCopy(chosenEntry.cardId,
                        chosenEntry.upgraded || upgradeResult);
                if (copy != null) {
                    p.hand.addToHand(copy);
                    copy.setCostForTurn(0);
                    copy.superFlash();
                    copy.applyPowers();
                    p.hand.refreshHandLayout();
                }
            }
        } else {
            resolveRational(p, chosen);
        }

        if (VincentBuffs.pigmentPrecipitation > 0) {
            pigmentDraw = 1 + ((frenzyMode && VincentBuffs.pigmentPrecipitation >= 2) ? 1 : 0);
            AbstractDungeon.actionManager.addToBottom(new DrawCardAction(p, pigmentDraw));
        }
        return true;
    }

    private static void resolveRational(AbstractPlayer p, List<AbstractCard> chosen) {
        int sum = 0;
        boolean sample = VincentBuffs.inkSampleActive;
        VincentBuffs.inkSampleActive = false;
        int index = 0;
        for (AbstractCard c : chosen) {
            sum += PaletteAction.numberOf(c);
            if (sample && index == 0) {
                // 调墨取样：第一张材料保留在手牌（与真实流程 addToTop 相同位置），不弃置。
                p.hand.group.remove(c);
                p.hand.addToTop(c);
            } else {
                p.hand.moveToDiscardPile(c);
            }
            index++;
        }
        p.hand.refreshHandLayout();

        int y = sum % VincentState.MAX_NUMBER;
        if (y == 0) {
            y = VincentState.MAX_NUMBER;
        }

        AbstractCard found = findMatching(p.drawPile, y);
        if (found != null) {
            p.hand.moveToHand(found, p.drawPile);
            p.hand.refreshHandLayout();
            return;
        }
        found = findMatching(p.discardPile, y);
        if (found != null) {
            p.hand.moveToHand(found, p.discardPile);
            p.hand.refreshHandLayout();
            return;
        }

        // 直接加入手牌：沙盒不渲染 ShowCardAndAddToHandEffect，不能把牌留在 effectList 里。
        SketchDraft draft = new SketchDraft(y);
        draft.setCostForTurn(0);
        p.hand.addToHand(draft);
        draft.applyPowers();
        p.hand.refreshHandLayout();
    }

    private static void restoreExcludedBeforeResolve(AbstractPlayer p, List<AbstractCard> materials) {
        Set<AbstractCard> materialSet = new HashSet<>(materials);
        List<AbstractCard> excluded = new ArrayList<>();
        for (AbstractCard c : p.hand.group) {
            if (!materialSet.contains(c)) {
                excluded.add(c);
            }
        }
        if (excluded.isEmpty()) {
            return;
        }
        p.hand.group.removeAll(excluded);
        for (AbstractCard c : excluded) {
            p.hand.addToTop(c);
        }
        p.hand.refreshHandLayout();
    }

    private static boolean validMaterials(AbstractPlayer p, List<AbstractCard> materials) {
        if (materials == null) {
            return false;
        }
        int min = VincentState.getPaletteRequired();
        int max = VincentState.getPaletteMaxSelect();
        if (materials.size() < min || materials.size() > max) {
            return false;
        }
        boolean frenzyMode = VincentState.isFrenzy();
        Set<AbstractCard> seen = new HashSet<>();
        for (AbstractCard c : materials) {
            if (c == null || !seen.add(c)) {
                return false;
            }
            if (!p.hand.group.contains(c)) {
                return false;
            }
            if (!PaletteAction.isPaletteMaterial(c, frenzyMode)) {
                return false;
            }
        }
        return true;
    }

    private static ArtworkPool poolOf(List<AbstractCard> materials) {
        if (materials == null || materials.isEmpty()) {
            return null;
        }
        int hueA = PaletteAction.hueOf(materials.get(0));
        int hueB = materials.size() > 1 ? PaletteAction.hueOf(materials.get(1)) : hueA;
        return ArtworkPool.fromHues(hueA, hueB);
    }

    private static AbstractCard findMatching(com.megacrit.cardcrawl.cards.CardGroup group, int targetNumber) {
        List<AbstractCard> matches = new ArrayList<>();
        for (AbstractCard c : group.group) {
            if (PaletteAction.numberOf(c) == targetNumber) {
                matches.add(c);
            }
        }
        if (matches.isEmpty()) {
            return null;
        }
        return matches.get(AbstractDungeon.cardRandomRng.random(matches.size() - 1));
    }
}
