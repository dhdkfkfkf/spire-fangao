package com.fangao.sts.state;

import com.fangao.sts.util.RetainHint;
import com.megacrit.cardcrawl.cards.AbstractCard;

import java.util.ArrayList;
import java.util.List;

/**
 * 文森特战斗内的能力牌等级与回合/战斗计数器。
 * 等级：0 未拥有，1 基础，2 升级。
 */
public final class VincentBuffs {

    // ---- 能力牌等级（整场战斗有效）----
    public static int goldenComposition = 0;      // 黄金构图
    public static int studioLamp = 0;             // 画室灯火
    public static int concentricRings = 0;        // 同心圆阵
    public static int pigmentPrecipitation = 0;   // 颜料沉淀
    public static int ignitionThreshold = 0;      // 燃点阈值
    public static int materialReuse = 0;          // 耗材再利用
    public static int inverseLight = 0;           // 逆光笔触
    public static int infiniteFractal = 0;        // 无限分形
    public static int selfPortraitEngraving = 0;  // 自画像铭刻
    public static int lossResonance = 0;          // 失控共鸣
    public static int axiomEye = 0;               // 公理之眼
    public static int everBurningStudio = 0;      // 永燃画室

    // ---- 整场战斗计数器 ----
    public static int selfPortraitHealsUsed = 0;
    public static boolean materialReuseUsed = false;

    // ---- 每回合计数/标记 ----
    public static int attacksPlayedThisTurn = 0;
    public static int skillsPlayedThisTurn = 0;
    public static int cardsExhaustedThisTurn = 0;
    public static boolean triggeredDivisorThisTurn = false;
    public static boolean triggeredMultipleThisTurn = false;
    public static boolean firstDivisorUsed = false;
    public static boolean firstMultipleUsed = false;
    public static boolean firstAttackUsed = false;
    public static boolean firstSkillUsed = false;
    /** 公理之眼本回合已触发次数（基础 1 次，升级后 2 次）。 */
    public static int axiomRationalUsed = 0;
    public static int fractalFrenzyUsed = 0;
    public static int everBurningUsed = 0;
    public static boolean debuffImmuneThisTurn = false;
    public static boolean skipNextFrenzyHpCost = false;
    public static boolean inkSampleActive = false;
    public static boolean nextPaletteSingle = false;
    public static boolean pendingNextCardDivisorDraw = false;
    public static int pendingBrokenAdd = 0;
    public static boolean forceBrokenZeroAfterPlay = false;

    // ---- 遗物计数器 ----
    /** 黄房子里的黄金尺：本回合首次约数/倍数格挡是否已触发。 */
    public static boolean goldenRulerTriggeredThisTurn = false;
    /** 洗笔水罐：本回合首次狂热消耗返能是否已触发。 */
    public static boolean washJarUsedThisTurn = false;
    /** 断弦圆规：本回合结束武装的「下张攻击牌 +3」是否待消费（跨回合保留）。 */
    public static boolean brokenCompassArmed = false;
    /** 测距单片镜：本回合是否已校准过一张未命中的牌。 */
    public static boolean monocleUsedThisTurn = false;

    /** 画布折叠：下回合开始时仍在手牌则耗能 -1。不随每回合重置清空，只在次回合开始消费。 */
    public static final List<AbstractCard> nextTurnDiscountCards = new ArrayList<>();

    /** 动态补了「保留」词条的非梵高牌，用于回合开始恢复原描述。 */
    public static final List<AbstractCard> retainHintCards = new ArrayList<>();
    public static final List<String> retainHintDescriptions = new ArrayList<>();

    private VincentBuffs() {
    }

    public static void resetBattle() {
        goldenComposition = 0;
        studioLamp = 0;
        concentricRings = 0;
        pigmentPrecipitation = 0;
        ignitionThreshold = 0;
        materialReuse = 0;
        inverseLight = 0;
        infiniteFractal = 0;
        selfPortraitEngraving = 0;
        lossResonance = 0;
        axiomEye = 0;
        everBurningStudio = 0;
        selfPortraitHealsUsed = 0;
        materialReuseUsed = false;
        brokenCompassArmed = false;
        nextTurnDiscountCards.clear();
        RetainHint.clearTracking();
        resetTurn();
    }

    public static void resetTurn() {
        attacksPlayedThisTurn = 0;
        skillsPlayedThisTurn = 0;
        cardsExhaustedThisTurn = 0;
        triggeredDivisorThisTurn = false;
        triggeredMultipleThisTurn = false;
        firstDivisorUsed = false;
        firstMultipleUsed = false;
        firstAttackUsed = false;
        firstSkillUsed = false;
        axiomRationalUsed = 0;
        fractalFrenzyUsed = 0;
        everBurningUsed = 0;
        debuffImmuneThisTurn = false;
        skipNextFrenzyHpCost = false;
        inkSampleActive = false;
        nextPaletteSingle = false;
        pendingNextCardDivisorDraw = false;
        pendingBrokenAdd = 0;
        forceBrokenZeroAfterPlay = false;
        goldenRulerTriggeredThisTurn = false;
        washJarUsedThisTurn = false;
        monocleUsedThisTurn = false;
    }
}
