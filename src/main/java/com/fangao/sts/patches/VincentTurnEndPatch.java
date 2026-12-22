package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/** 回合结束时清理只在「本回合」生效的状态（夜间露天咖啡座免能、柏树减伤、永恒之门）。 */
@SpirePatch(clz = AbstractRoom.class, method = "endTurn")
public class VincentTurnEndPatch {

    @SpirePrefixPatch
    public static void Prefix() {
        VincentState.onPlayerTurnEnd();
    }
}
