package com.fangao.sts.actions;

import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.cards.derived.SketchDraft;
import com.fangao.sts.state.ArtworkCollection;
import com.fangao.sts.state.ArtworkPool;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.VincentBuffs;
import com.fangao.sts.state.VincentState;
import com.fangao.sts.ui.FangaoToast;
import com.fangao.sts.util.FangaoAudio;
import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndAddToHandEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * 调色盘（无使用次数限制）：
 * 理性：弃 2 张手牌 → Y=(A+B) mod 12（余 0 视为 12）→ 抽牌堆 / 弃牌堆找号数 Y 的牌加入手牌，
 *       找不到则生成《素描草稿》加入手牌。
 * 狂热：消耗 2 张手牌 → 按色相进入对应著作池 → 0 张无事发生 / 1 张直接获得 / 2-3 张选 1 张加入手牌。
 */
public class PaletteAction extends AbstractGameAction {

    private int required;
    private final List<AbstractCard> excluded = new ArrayList<>();
    private final List<AbstractCard> chosen = new ArrayList<>();
    private boolean frenzyMode = false;
    private int phase = 0;
    private float selectDelay = 0.0F;
    private CardGroup artworkChoices = null;

    public PaletteAction() {
        this(2);
    }

    public PaletteAction(int required) {
        this.required = Math.max(1, required);
        this.actionType = ActionType.CARD_MANIPULATION;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    public static int hueOf(AbstractCard c) {
        if (c instanceof AbstractVincentCard) {
            return ((AbstractVincentCard) c).getHue();
        }
        return AbstractVincentCard.HUE_NONE;
    }

    public static int numberOf(AbstractCard c) {
        if (c instanceof AbstractVincentCard) {
            return ((AbstractVincentCard) c).getNumber();
        }
        return 0;
    }

    public static boolean isPaletteMaterial(AbstractCard c, boolean frenzy) {
        if (c == null) {
            return false;
        }
        if (frenzy) {
            int h = hueOf(c);
            return h == AbstractVincentCard.HUE_RED
                    || h == AbstractVincentCard.HUE_YELLOW
                    || h == AbstractVincentCard.HUE_BLUE;
        }
        return numberOf(c) > 0;
    }

    public static int countMaterials(AbstractPlayer p, boolean frenzy) {
        if (p == null) {
            return 0;
        }
        int count = 0;
        for (AbstractCard c : p.hand.group) {
            if (isPaletteMaterial(c, frenzy)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public void update() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p == null) {
            this.isDone = true;
            return;
        }

        if (phase == 0) {
            frenzyMode = VincentState.isFrenzy();
            required = VincentState.getPaletteRequired();
            if (countMaterials(p, frenzyMode) < required) {
                FangaoToast.show(FangaoText.get(9, "手牌不足，无法使用调色盘"));
                this.isDone = true;
                return;
            }
            excluded.clear();
            for (AbstractCard c : p.hand.group) {
                if (!isPaletteMaterial(c, frenzyMode)) {
                    excluded.add(c);
                }
            }
            if (!excluded.isEmpty()) {
                p.hand.group.removeAll(excluded);
            }
            String prompt = frenzyMode
                    ? String.format(FangaoText.get(8, "选择 %d 张手牌消耗，进行混色"), required)
                    : String.format(FangaoText.get(7, "选择 %d 张手牌弃掉，计算调色点数"), required);
            // 借鉴字修：anyNumber = true 时确定键始终可用（最多选 required 张），
            // 一张不选直接点确定即取消；canPickZero = true 强制保留取消入口。
            AbstractDungeon.handCardSelectScreen.open(prompt, required, true, true);
            phase = 1;
            return;
        }

        if (phase == 1) {
            if (AbstractDungeon.handCardSelectScreen.wereCardsRetrieved) {
                restoreExcluded(p);
                this.isDone = true;
                return;
            }
            int pickedCount = AbstractDungeon.handCardSelectScreen.selectedCards.group.size();
            if (pickedCount < required) {
                // 确认时不足 required 张（含 0 张确定 / 取消）：视为取消，
                // 把已选牌放回手牌并恢复被暂时隐藏的其他手牌，不消耗任何次数/增益。
                if (pickedCount > 0) {
                    for (AbstractCard c : new ArrayList<>(
                            AbstractDungeon.handCardSelectScreen.selectedCards.group)) {
                        c.unhover();
                        c.unfadeOut();
                        c.stopGlowing();
                        p.hand.addToTop(c);
                    }
                }
                AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
                AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();
                restoreExcluded(p);
                p.hand.refreshHandLayout();
                this.isDone = true;
                return;
            }

            chosen.clear();
            chosen.addAll(AbstractDungeon.handCardSelectScreen.selectedCards.group);
            AbstractDungeon.handCardSelectScreen.wereCardsRetrieved = true;
            AbstractDungeon.handCardSelectScreen.selectedCards.group.clear();
            restoreExcluded(p);
            FangaoAudio.play(FangaoAudio.PALETTE_CONFIRM);
            // 确认选牌后触发调色盘骨架动作（理性/狂热不同动作；取消不触发）。
            if (p instanceof com.fangao.sts.characters.Vincent) {
                ((com.fangao.sts.characters.Vincent) p).playPaletteAnimation();
            }

            // 选牌确认后才消耗「下次只需 1 张」增益。
            if (VincentBuffs.nextPaletteSingle) {
                VincentBuffs.nextPaletteSingle = false;
            }

            if (frenzyMode) {
                resolveFrenzy(p);
            } else {
                resolveRational(p);
                this.isDone = true;
            }
            if (VincentBuffs.pigmentPrecipitation > 0) {
                int draw = 1 + ((frenzyMode && VincentBuffs.pigmentPrecipitation >= 2) ? 1 : 0);
                AbstractDungeon.actionManager.addToBottom(new DrawCardAction(p, draw));
            }
            return;
        }

        if (phase == 2) {
            if (selectDelay > 0.0F) {
                selectDelay -= com.badlogic.gdx.Gdx.graphics.getDeltaTime();
                return;
            }
            if (AbstractDungeon.gridSelectScreen.selectedCards.isEmpty()) {
                // 网格界面已关闭却没选牌：视为取消，避免卡死。
                if (artworkChoices != null) {
                    artworkChoices.clear();
                    artworkChoices = null;
                }
                chosen.clear();
                this.isDone = true;
                return;
            }
            AbstractCard picked = AbstractDungeon.gridSelectScreen.selectedCards.get(0);
            AbstractDungeon.gridSelectScreen.selectedCards.clear();
            if (picked != null) {
                if (artworkChoices != null) {
                    artworkChoices.group.remove(picked);
                }
                p.hand.addToHand(picked);
                picked.setCostForTurn(0);
                picked.superFlash();
                p.hand.refreshHandLayout();
            }
            chosen.clear();
            this.isDone = true;
        }
    }

    private void restoreExcluded(AbstractPlayer p) {
        if (excluded.isEmpty()) {
            return;
        }
        for (AbstractCard c : excluded) {
            p.hand.addToTop(c);
        }
        excluded.clear();
        p.hand.refreshHandLayout();
    }

    private void resolveRational(AbstractPlayer p) {
        int sum = 0;
        boolean sample = VincentBuffs.inkSampleActive;
        VincentBuffs.inkSampleActive = false;
        int index = 0;
        for (AbstractCard c : chosen) {
            sum += numberOf(c);
            if (sample && index == 0) {
                // 调墨取样：返还 1 张被弃掉的牌到手牌（不触发弃牌）。
                p.hand.addToTop(c);
            } else {
                p.hand.moveToDiscardPile(c);
            }
            index++;
        }
        if (sample) {
            p.hand.refreshHandLayout();
        }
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

        SketchDraft draft = new SketchDraft(y);
        AbstractDungeon.effectList.add(new ShowCardAndAddToHandEffect(draft));
    }

    private static AbstractCard findMatching(CardGroup group, int targetNumber) {
        List<AbstractCard> matches = new ArrayList<>();
        for (AbstractCard c : group.group) {
            if (numberOf(c) == targetNumber) {
                matches.add(c);
            }
        }
        if (matches.isEmpty()) {
            return null;
        }
        return matches.get(AbstractDungeon.cardRandomRng.random(matches.size() - 1));
    }

    private void resolveFrenzy(AbstractPlayer p) {
        int hueA = chosen.size() > 0 ? hueOf(chosen.get(0)) : AbstractVincentCard.HUE_NONE;
        int hueB;
        if (chosen.size() > 1) {
            hueB = hueOf(chosen.get(1));
        } else {
            // 单张调色：按同色池（红红 / 黄黄 / 蓝蓝）处理。
            hueB = hueA;
        }
        ArtworkPool pool = ArtworkPool.fromHues(hueA, hueB);

        for (AbstractCard c : chosen) {
            p.hand.moveToExhaustPile(c);
        }
        p.hand.refreshHandLayout();

        if (pool == null) {
            chosen.clear();
            this.isDone = true;
            return;
        }
        List<ArtworkCollection.Entry> collected = ArtworkCollection.get(pool);
        if (collected.isEmpty()) {
            FangaoToast.show(String.format(
                    FangaoText.get(11, "「%s」暂无收录的著作牌"), pool.displayName()));
            chosen.clear();
            this.isDone = true;
            return;
        }

        if (collected.size() == 1) {
            ArtworkCollection.Entry e = collected.get(0);
            AbstractCard copy = ArtworkRegistry.createCopy(e.cardId, e.upgraded);
            if (copy != null) {
                AbstractDungeon.effectList.add(new ShowCardAndAddToHandEffect(copy));
            }
            chosen.clear();
            this.isDone = true;
            return;
        }

        // 2 张二选一 / 3 张三选一：复用原版 GridCardSelectScreen。
        CardGroup choices = new CardGroup(CardGroup.CardGroupType.UNSPECIFIED);
        for (ArtworkCollection.Entry e : collected) {
            AbstractCard copy = ArtworkRegistry.createCopy(e.cardId, e.upgraded);
            if (copy != null) {
                choices.addToTop(copy);
            }
        }
        if (choices.isEmpty()) {
            chosen.clear();
            this.isDone = true;
            return;
        }
        artworkChoices = choices;
        // 清掉上一次网格界面可能残留的选择，避免取消时被误当成这次选的牌。
        AbstractDungeon.gridSelectScreen.selectedCards.clear();
        AbstractDungeon.gridSelectScreen.open(choices, 1,
                FangaoText.get(24, "选择 1 张著作牌使用"), false, false, true, false);
        // 原版 open() 只有在升级/变化/移除或商店上下文才会自动显示取消按钮；
        // 这里手动显示，保证网格界面也能取消退出（对应上方 phase 2 的空选处理）。
        AbstractDungeon.overlayMenu.cancelButton.show(
                com.megacrit.cardcrawl.screens.select.GridCardSelectScreen.TEXT[1]);
        phase = 2;
        selectDelay = 0.20F;
    }
}
