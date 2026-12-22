package com.fangao.sts.patches;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.fangao.sts.events.YellowHouseManuscriptEvent;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;

/**
 * 「黄房子里的算稿」只在第 1~2 层问号房出现。
 * BaseMod 在地牢构造时（floorNum 还是 0）就判定 spawnCondition 并把事件加入 eventList，
 * 无法直接用 spawnCondition 限制楼层；因此先正常加入第一幕事件表，
 * 每次抽取事件前，若已不在第 1~2 层（或不是梵高），就把该事件从事件表中移除。
 */
@SpirePatch(clz = AbstractDungeon.class, method = "getEvent",
        paramtypes = {"com.megacrit.cardcrawl.random.Random"})
public class YellowHouseEventFloorPatch {

    @SpirePrefixPatch
    public static void Prefix() {
        if (!YellowHouseManuscriptEvent.isEligible()) {
            AbstractDungeon.eventList.remove(YellowHouseManuscriptEvent.ID);
        }
    }
}
