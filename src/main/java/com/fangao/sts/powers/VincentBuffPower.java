package com.fangao.sts.powers;

import com.fangao.sts.util.FangaoText;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.CardStrings;
import com.megacrit.cardcrawl.powers.AbstractPower;

/**
 * 能力牌的纯显示 Buff：只在状态栏显示图标与说明，实际效果仍由 VincentBuffs 静态字段结算。
 */
public class VincentBuffPower extends AbstractPower {

    private String desc;

    public VincentBuffPower(AbstractCreature owner, String id, String name, String description,
                            String iconKey, int amount) {
        this.ID = id;
        this.name = name;
        this.desc = description;
        this.description = description;
        this.owner = owner;
        this.amount = amount;
        this.type = PowerType.BUFF;
        PowerIcons.apply(this, iconKey);
        updateDescription();
    }

    @Override
    public void updateDescription() {
        this.description = this.desc;
    }

    void refresh(String name, String description, int level) {
        this.name = name;
        this.desc = description;
        if (level > this.amount) {
            this.amount = level;
        }
        updateDescription();
    }

    @Override
    public void stackPower(int stackAmount) {
        if (stackAmount > this.amount) {
            this.amount = stackAmount;
        }
    }

    /** 打出能力牌时在状态栏添加/刷新对应 Buff 图标（level：1 基础，2 升级）。 */
    public static void apply(AbstractPlayer p, String cardId, int level) {
        if (p == null || AbstractDungeon.actionManager == null) {
            return;
        }
        CardStrings cs = CardCrawlGame.languagePack.getCardStrings(cardId);
        String name = (cs != null && cs.NAME != null) ? cs.NAME : cardId;
        String description = "";
        if (cs != null) {
            if (level >= 2 && cs.UPGRADE_DESCRIPTION != null && !cs.UPGRADE_DESCRIPTION.isEmpty()) {
                description = cs.UPGRADE_DESCRIPTION;
            } else if (cs.DESCRIPTION != null) {
                description = cs.DESCRIPTION;
            }
        }
        description = FangaoText.plainKeywordText(description).replace(" NL ", System.lineSeparator());
        AbstractPower existing = p.getPower(cardId);
        if (existing instanceof VincentBuffPower) {
            ((VincentBuffPower) existing).refresh(name, description, level);
            return;
        }
        String iconKey = cardId;
        int colon = iconKey.indexOf(':');
        if (colon >= 0 && colon + 1 < iconKey.length()) {
            iconKey = iconKey.substring(colon + 1);
        }
        AbstractDungeon.actionManager.addToBottom(
                new ApplyPowerAction(p, p,
                        new VincentBuffPower(p, cardId, name, description, iconKey, level), level));
    }
}
