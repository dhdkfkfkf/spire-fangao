package com.fangao.sts.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** 目标仍存活且生命低于一半时，追加一次伤害（用于叼着香烟的骷髅）。 */
public class DamageIfTargetBelowHalfAction extends AbstractGameAction {

    private final AbstractCreature source;
    private final AbstractMonster target;
    private final int damage;
    private final AbstractGameAction.AttackEffect effect;

    /** 简化构造：直接用玩家作为伤害来源。 */
    public DamageIfTargetBelowHalfAction(AbstractCreature source, AbstractMonster target, int damage,
                                         AbstractGameAction.AttackEffect effect) {
        this.source = source;
        this.target = target;
        this.damage = damage;
        this.effect = effect;
        this.actionType = ActionType.DAMAGE;
        this.duration = Settings.ACTION_DUR_FAST;
    }

    @Override
    public void update() {
        if (target != null && !target.isDeadOrEscaped() && target.currentHealth > 0
                && target.currentHealth < target.maxHealth / 2.0F) {
            addToTop(new DamageAction(target,
                    new DamageInfo(source, damage, DamageInfo.DamageType.NORMAL), effect));
        }
        this.isDone = true;
    }
}
