package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.state.VincentBuffs;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.powers.AbstractPower;

import java.lang.reflect.Field;

/** 几何圣殿：本回合免疫减益（拦截以玩家为目标的减益应用）。 */
@SpirePatch(clz = ApplyPowerAction.class, method = "update")
public class DebuffImmunePatch {

    private static Field powerField;

    @SpirePrefixPatch
    public static void Prefix(ApplyPowerAction __instance) {
        if (!VincentBuffs.debuffImmuneThisTurn) {
            return;
        }
        AbstractPlayer p = AbstractDungeon.player;
        if (!(p instanceof com.fangao.sts.characters.Vincent) || __instance.target != p) {
            return;
        }
        try {
            if (powerField == null) {
                powerField = ApplyPowerAction.class.getDeclaredField("powerToApply");
                powerField.setAccessible(true);
            }
            Object power = powerField.get(__instance);
            if (power instanceof AbstractPower && ((AbstractPower) power).type == AbstractPower.PowerType.DEBUFF) {
                __instance.isDone = true;
            }
        } catch (Exception ignored) {
            // 反射失败时不做拦截，不影响正常流程。
        }
    }
}
