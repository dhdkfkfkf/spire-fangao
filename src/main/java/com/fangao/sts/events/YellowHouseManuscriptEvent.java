package com.fangao.sts.events;

import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.normal.CommonSkills;
import com.fangao.sts.cards.switchcards.EmotionalFlood;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.state.FangaoSave;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.events.AbstractImageEvent;
import com.megacrit.cardcrawl.localization.EventStrings;

/**
 * 黄房子里的算稿：仅限梵高、第 1~2 层问号房。
 * 选项 1 为下场比赛预设 X=12 并给《基准校准》；选项 2 失去 6 生命、给《情绪决堤》并让下场开局失控 +1；选项 3 离开。
 */
public class YellowHouseManuscriptEvent extends AbstractImageEvent {

    public static final String ID = FangaoMod.makeID("YellowHouseManuscript");

    private static final EventStrings STRINGS = CardCrawlGame.languagePack.getEventString(ID);
    private static final String NAME = STRINGS != null && STRINGS.NAME != null ? STRINGS.NAME : "黄房子里的算稿";
    private static final String[] FALLBACK = {
            "墙上钉满用炭笔画出的同心圆与除法表，桌角却摊着一摊还没干透的群青。你伸手去碰那把黄铜直尺，尺身突然发烫，把你刚才算错的那行数字烧成了焦黑的螺旋。",
            "[擦去焦痕] 下次战斗基准号 X 设为 12；获得 1 张《基准校准》。",
            "[蘸取群青] 失去 6 点生命；获得 1 张《情绪决堤》；下次战斗开局失控计数 +1。",
            "[合上画夹] 离开。",
            "你擦去焦黑的螺旋，数字重新归位。尺身渐渐冷却，像什么都没发生过。",
            "群青沾上指尖，灼热顺着血脉蔓延。你听见笔触在耳边低语。",
            "你合上画夹，把墙上的算式留在身后。",
            "[离开]"
    };
    private static final String[] D = STRINGS != null && STRINGS.DESCRIPTIONS != null
            && STRINGS.DESCRIPTIONS.length >= 8 ? STRINGS.DESCRIPTIONS : FALLBACK;

    private int screen = 0;

    public YellowHouseManuscriptEvent() {
        super(NAME, D[0], FangaoMod.makeImagePath("events/yellow_house_manuscript.png"));
        this.imageEventText.setDialogOption(D[1]);
        this.imageEventText.setDialogOption(D[2]);
        this.imageEventText.setDialogOption(D[3]);
    }

    /** 是否处于可遇到该事件的条件：梵高且第 1~2 层。 */
    public static boolean isEligible() {
        return AbstractDungeon.player instanceof Vincent
                && AbstractDungeon.floorNum >= 1
                && AbstractDungeon.floorNum <= 2;
    }

    @Override
    protected void buttonEffect(int buttonPressed) {
        if (this.screen != 0) {
            openMap();
            return;
        }
        this.screen = 1;
        String result;
        if (buttonPressed == 0) {
            CommonSkills.BaseCalibration card = new CommonSkills.BaseCalibration();
            AbstractDungeon.player.masterDeck.addToTop(card);
            FangaoSave.setNextBattleX(12);
            result = D[4];
        } else if (buttonPressed == 1) {
            AbstractDungeon.player.damage(new DamageInfo(null, 6, DamageInfo.DamageType.HP_LOSS));
            EmotionalFlood card = new EmotionalFlood();
            AbstractDungeon.player.masterDeck.addToTop(card);
            FangaoSave.addNextBattleBroken(1);
            result = D[5];
        } else {
            result = D[6];
        }
        this.imageEventText.updateBodyText(result);
        this.imageEventText.updateDialogOption(0, D[7]);
        this.imageEventText.clearRemainingOptions();
    }
}
