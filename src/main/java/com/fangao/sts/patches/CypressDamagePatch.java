package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;

/** 柏树：本回合受到的下一次攻击伤害按百分比减少。 */
@SpirePatch(clz = AbstractPlayer.class, method = "damage", paramtypez = {DamageInfo.class})
public class CypressDamagePatch {

    @SpirePrefixPatch
    public static void Prefix(AbstractPlayer __instance, DamageInfo info) {
        if (!VincentState.isCypressActive() || info == null) {
            return;
        }
        if (info.type != DamageInfo.DamageType.NORMAL) {
            return;
        }
        if (info.owner == null || info.owner == __instance) {
            return;
        }
        int percent = VincentState.getCypressPercent();
        info.output = Math.max(0, (int) Math.floor(info.output * (100 - percent) / 100.0F));
        VincentState.consumeCypress();
    }
}
