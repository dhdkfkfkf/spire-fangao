package com.fangao.sts.state;

import com.fangao.sts.cards.AbstractVincentCard;
import com.fangao.sts.cards.artwork.AbstractArtworkCard;
import com.fangao.sts.cards.derived.FractalAfterimage;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.powers.VincentNumberPower;
import com.fangao.sts.util.FangaoAudio;
import com.fangao.sts.relics.BrokenCompassRelic;
import com.fangao.sts.relics.GoldenRulerRelic;
import com.fangao.sts.relics.RangingMonocleRelic;
import com.fangao.sts.relics.SaintRemyEaselRelic;
import com.fangao.sts.relics.StarryPaletteBoxRelic;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.actions.common.HealAction;
import com.megacrit.cardcrawl.actions.common.LoseHPAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndAddToHandEffect;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 文森特战斗状态与核心规则（理性 / 狂热、基准号数 X、构图链、失控计数、能力牌触发）。
 */
public final class VincentState {

    public static final int DEFAULT_X = 6;
    public static final int MIN_NUMBER = 1;
    public static final int MAX_NUMBER = 12;
    public static final int DEFAULT_FRENZY_THRESHOLD = 3;

    private static boolean frenzy = false;
    private static int x = DEFAULT_X;
    private static int broken = 0;

    /** 黄房子：下一张打出的牌额外结算一次。 */
    private static boolean nextCardDouble = false;
    /** 夜间露天咖啡座：下一张打出的牌本回合耗能为 0。 */
    private static boolean nextCardFree = false;
    /** 柏树：本回合受到的下一次攻击伤害减少的百分比（0 表示未激活）。 */
    private static int cypressPercent = 0;
    /** 永恒之门：本回合每有一张牌进入消耗堆，额外获得的格挡（0 表示未激活）。 */
    private static int eternalGateBlock = 0;

    private static final Deque<PlayContext> PLAY_STACK = new ArrayDeque<>();
    /** 标记「在狂热态打出」的牌，用于牌结算后才进入消耗堆时仍能触发狂热消耗类效果。 */
    private static final Map<AbstractCard, Boolean> FRENZY_PLAYED = new WeakHashMap<>();

    private static final class PlayContext {
        boolean wasFrenzy;
        boolean chainTriggered;
        boolean doubleNext;
        boolean brokenCompassHit;
        AbstractCard card;
        boolean restoreExhaust;
    }

    private VincentState() {
    }

    public static void resetForBattle() {
        frenzy = false;
        x = DEFAULT_X;
        broken = 0;
        nextCardDouble = false;
        nextCardFree = false;
        cypressPercent = 0;
        eternalGateBlock = 0;
        PLAY_STACK.clear();
        FRENZY_PLAYED.clear();
        VincentBuffs.resetBattle();
        ArtworkRewards.resetForBattle();
        // 事件「黄房子里的算稿」等跨战斗待生效效果：在基线重置后覆盖一次，然后清除。
        int pendingX = FangaoSave.pendingNextBattleX;
        int pendingBroken = FangaoSave.pendingNextBattleBroken;
        FangaoSave.resetPending();
        if (pendingX > 0) {
            x = wrapNumber(pendingX);
        }
        if (pendingBroken > 0) {
            broken = pendingBroken;
        }
        FangaoSave.loadedFromSave = false;
        syncNumberDisplay();
    }

    /** 把当前基准号数 / 失控计数同步到状态栏的「基准号数」Buff。 */
    public static void syncNumberDisplay() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p instanceof Vincent) {
            VincentNumberPower.sync(p);
        }
    }

    /** 玩家回合结束（AbstractRoom.endTurn 前缀）时清理本回合临时状态。 */
    public static void onPlayerTurnEnd() {
        AbstractPlayer p = AbstractDungeon.player;
        if (p instanceof Vincent && p.hasRelic(BrokenCompassRelic.ID)
                && !frenzy
                && !VincentBuffs.triggeredDivisorThisTurn
                && !VincentBuffs.triggeredMultipleThisTurn) {
            VincentBuffs.brokenCompassArmed = true;
            p.getRelic(BrokenCompassRelic.ID).flash();
        }
        nextCardFree = false;
        cypressPercent = 0;
        eternalGateBlock = 0;
        VincentBuffs.resetTurn();
    }

    public static boolean isPlayer(Object p) {
        return p instanceof Vincent;
    }

    public static boolean isFrenzy() {
        return frenzy;
    }

    /** 是否处于真正进行中的战斗（战斗胜利/死亡结算后返回 false，用于卡面显示切回理性数值）。 */
    public static boolean isInCombat() {
        try {
            AbstractRoom room = AbstractDungeon.getCurrRoom();
            return room != null
                    && room.phase == AbstractRoom.RoomPhase.COMBAT
                    && !room.isBattleOver;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** 战斗结束时清理战斗内双态：狂热不会带到战斗外卡牌/图鉴显示。 */
    public static void onCombatEnd() {
        frenzy = false;
        broken = 0;
        nextCardDouble = false;
        nextCardFree = false;
        cypressPercent = 0;
        eternalGateBlock = 0;
        PLAY_STACK.clear();
        FRENZY_PLAYED.clear();
        syncNumberDisplay();
    }

    public static int getX() {
        return x;
    }

    public static void setX(int value) {
        x = wrapNumber(value);
        syncNumberDisplay();
    }

    public static int getBroken() {
        return broken;
    }

    public static void setBroken(int value) {
        broken = Math.max(0, value);
        syncNumberDisplay();
    }

    public static void addBroken(int delta) {
        broken = Math.max(0, broken + delta);
        syncNumberDisplay();
    }

    /** 失控阈值 = 基础 3 + 能力修正（燃点阈值 +1/+2）。 */
    public static int getFrenzyThreshold() {
        int threshold = DEFAULT_FRENZY_THRESHOLD;
        if (VincentBuffs.ignitionThreshold >= 2) {
            threshold += 2;
        } else if (VincentBuffs.ignitionThreshold >= 1) {
            threshold += 1;
        }
        return threshold;
    }

    /** 兼容旧接口：阈值由基础值 + 能力/遗物修正动态计算，不再直接覆盖。 */
    public static void setFrenzyThreshold(int value) {
    }

    public static boolean triggeredDivisorOrMultipleThisTurn() {
        return VincentBuffs.triggeredDivisorThisTurn || VincentBuffs.triggeredMultipleThisTurn;
    }

    public static boolean consumeFrenzyPlayed(AbstractCard card) {
        return card != null && Boolean.TRUE.equals(FRENZY_PLAYED.remove(card));
    }

    public static void enterFrenzy() {
        boolean wasFrenzy = frenzy;
        frenzy = true;
        broken = 0;
        refreshHandDisplay();
        syncNumberDisplay();
        if (!wasFrenzy) {
            FangaoAudio.play(FangaoAudio.ENTER_FRENZY);
        }
    }

    /**
     * 切回理性。X 变为切回理性那张牌的号数（无号数牌由卡牌传入牌面指定值）。
     * 先完成状态切换，再结算退出狂热的回血/抽牌：
     * - 《自画像铭刻》回复 5/7 生命（无次数限制）；
     * - 《圣雷米画架》回复 4 点生命并抽 1 张牌。
     */
    public static void switchToRational(int newX) {
        boolean wasFrenzy = frenzy;
        if (wasFrenzy) {
            // 切回理性的牌不支付狂热消耗：取消本次出牌的消耗标记，并暂存/恢复牌本身的消耗属性。
            protectSwitchCardFromFrenzyExhaust();
        }
        frenzy = false;
        broken = 0;
        x = wrapNumber(newX);
        refreshHandDisplay();
        syncNumberDisplay();
        if (wasFrenzy) {
            FangaoAudio.play(FangaoAudio.SWITCH_RATIONAL);
        }
        if (!wasFrenzy || AbstractDungeon.player == null || AbstractDungeon.actionManager == null) {
            return;
        }
        AbstractPlayer p = AbstractDungeon.player;
        if (VincentBuffs.selfPortraitEngraving > 0) {
            int heal = VincentBuffs.selfPortraitEngraving >= 2 ? 7 : 5;
            AbstractDungeon.actionManager.addToBottom(new HealAction(p, p, heal));
        }
        if (p.hasRelic(SaintRemyEaselRelic.ID)) {
            p.getRelic(SaintRemyEaselRelic.ID).flash();
            AbstractDungeon.actionManager.addToBottom(new HealAction(p, p, 4));
            AbstractDungeon.actionManager.addToBottom(new DrawCardAction(p, 1));
        }
    }

    private static void protectSwitchCardFromFrenzyExhaust() {
        PlayContext ctx = PLAY_STACK.peek();
        if (ctx == null || ctx.card == null) {
            return;
        }
        AbstractCard card = ctx.card;
        // 著作牌仍遵循“使用后消耗”的统一定位，即使效果切回理性也照常消耗。
        if (card instanceof AbstractArtworkCard) {
            return;
        }
        card.exhaustOnUseOnce = false;
        FRENZY_PLAYED.remove(card);
        if (card.exhaust) {
            card.exhaust = false;
            ctx.restoreExhaust = true;
        }
    }

    /**
     * 耗材再利用：当前消耗堆达到 5 张且本回合尚未触发时，获得能量与格挡。
     * 首次达成回合由消耗事件触发，之后每个回合开始时由回合开始订阅自动检查触发；
     * 每回合最多触发一次，消耗堆被清回 5 张以下时不触发。
     */
    public static void tryTriggerMaterialReuse(AbstractPlayer p) {
        if (p == null || VincentBuffs.materialReuse <= 0
                || VincentBuffs.materialReuseTriggeredThisTurn
                || p.exhaustPile == null || p.exhaustPile.size() < 5
                || AbstractDungeon.actionManager == null) {
            return;
        }
        VincentBuffs.materialReuseTriggeredThisTurn = true;
        boolean upg = VincentBuffs.materialReuse >= 2;
        int energy = upg ? 2 : 1;
        int block = isFrenzy() ? (upg ? 4 : 3) : (upg ? 9 : 6);
        AbstractDungeon.actionManager.addToBottom(new GainEnergyAction(energy));
        AbstractDungeon.actionManager.addToBottom(new GainBlockAction(p, p, block));
    }

    public static void setNextCardDouble(boolean value) {
        nextCardDouble = value;
    }

    public static void setNextCardFree(boolean value) {
        nextCardFree = value;
    }

    public static void setCypress(int percent) {
        cypressPercent = Math.max(0, Math.min(100, percent));
    }

    public static boolean isCypressActive() {
        return cypressPercent > 0;
    }

    public static int getCypressPercent() {
        return cypressPercent;
    }

    public static void consumeCypress() {
        cypressPercent = 0;
    }

    public static void setEternalGateBlock(int block) {
        eternalGateBlock = Math.max(0, block);
    }

    public static int getEternalGateBlock() {
        return eternalGateBlock;
    }

    public static int getPaletteRequired() {
        if (VincentBuffs.nextPaletteSingle) {
            return 1;
        }
        if (frenzy && AbstractDungeon.player != null
                && AbstractDungeon.player.hasRelic(StarryPaletteBoxRelic.ID)) {
            // 星空调色盒：狂热下调色盘可只投入 1 张牌（进入同色池），也允许继续投入 2 张进入双色池。
            return 1;
        }
        return 2;
    }

    /** 调色盘本次最多可选材料数：星空调色盒允许在 1 张与 2 张之间自由选择。 */
    public static int getPaletteMaxSelect() {
        int required = getPaletteRequired();
        if (frenzy && AbstractDungeon.player != null
                && AbstractDungeon.player.hasRelic(StarryPaletteBoxRelic.ID)) {
            return Math.max(required, 2);
        }
        return required;
    }

    /** 切换状态后让手牌的攻击/格挡面板立刻切换到对应列数值。 */
    private static void refreshHandDisplay() {
        if (AbstractDungeon.player == null || AbstractDungeon.player.hand == null) {
            return;
        }
        for (AbstractCard c : AbstractDungeon.player.hand.group) {
            c.applyPowers();
        }
    }

    public static int wrapNumber(int value) {
        int v = value;
        while (v < MIN_NUMBER) {
            v += MAX_NUMBER;
        }
        while (v > MAX_NUMBER) {
            v -= MAX_NUMBER;
        }
        return v;
    }

    public static int getCardNumber(AbstractCard card) {
        if (card instanceof AbstractVincentCard) {
            return ((AbstractVincentCard) card).getNumber();
        }
        return 0;
    }

    public static boolean isPrime(int n) {
        if (n < 2) {
            return false;
        }
        for (int i = 2; i * i <= n; i++) {
            if (n % i == 0) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------
    // 出牌前钩子
    // ------------------------------------------------------------------

    /**
     * 出牌前（AbstractPlayer.useCard Prefix）：
     * 理性态计算构图链与触发类能力；狂热态处理扣血/消耗/首次攻击与技能类能力。
     */
    public static void beforeCardPlayed(AbstractPlayer player, AbstractCard card, AbstractMonster target) {
        if (!(player instanceof Vincent) || card == null) {
            return;
        }
        PlayContext ctx = new PlayContext();
        ctx.card = card;
        ctx.wasFrenzy = frenzy;

        // 断弦圆规：本回合结束武装的下一张攻击牌 +3 伤害，在此消费并记录到本张牌上下文。
        if (card.type == AbstractCard.CardType.ATTACK && VincentBuffs.brokenCompassArmed) {
            VincentBuffs.brokenCompassArmed = false;
            ctx.brokenCompassHit = true;
        }

        if (nextCardFree) {
            nextCardFree = false;
            card.setCostForTurn(0);
        }
        if (nextCardDouble) {
            nextCardDouble = false;
            ctx.doubleNext = true;
        }

        if (frenzy) {
            // 狂热出牌始终消耗；仅「第一次狂热出牌不扣生命」时跳过失去生命与失控共鸣。
            FRENZY_PLAYED.put(card, Boolean.TRUE);
            card.exhaustOnUseOnce = true;
            boolean skipHp = VincentBuffs.skipNextFrenzyHpCost;
            if (skipHp) {
                VincentBuffs.skipNextFrenzyHpCost = false;
            } else {
                AbstractDungeon.actionManager.addToBottom(new LoseHPAction(player, player, 1));
                if (VincentBuffs.lossResonance > 0) {
                    AbstractMonster t = firstAliveMonster();
                    if (t != null) {
                        int dmg = (VincentBuffs.lossResonance >= 2 ? 6 : 4) * 2;
                        AbstractDungeon.actionManager.addToBottom(new DamageAction(t,
                                new DamageInfo(player, dmg, DamageInfo.DamageType.THORNS),
                                AbstractGameAction.AttackEffect.NONE));
                    }
                }
            }
            if (card.type == AbstractCard.CardType.ATTACK) {
                handleFrenzyAttack(player, target);
            } else if (card.type == AbstractCard.CardType.SKILL) {
                handleFrenzySkill(player);
            }
        } else {
            int number = getCardNumber(card);
            boolean isDiv = number > 0 && (x % number == 0);
            boolean isMul = number > 0 && (number % x == 0);

            // 公理之眼：理性每回合前 1 张（升级后前 2 张）牌判定时视为同时满足约数与倍数。
            int axiomLimit = VincentBuffs.axiomEye >= 2 ? 2 : 1;
            if (VincentBuffs.axiomEye > 0 && VincentBuffs.axiomRationalUsed < axiomLimit) {
                isDiv = true;
                isMul = true;
                VincentBuffs.axiomRationalUsed++;
            }
            if (card instanceof AbstractVincentCard && ((AbstractVincentCard) card).treatsAsBothTriggers()) {
                isDiv = true;
                isMul = true;
            }
            // 测距单片镜：理性下每回合第一张完全未命中的牌，校准为同时触发约数与倍数。
            if (!isDiv && !isMul && !VincentBuffs.monocleUsedThisTurn
                    && player.hasRelic(RangingMonocleRelic.ID)) {
                VincentBuffs.monocleUsedThisTurn = true;
                player.getRelic(RangingMonocleRelic.ID).flash();
                isDiv = true;
                isMul = true;
            }

            if (isDiv) {
                VincentBuffs.triggeredDivisorThisTurn = true;
                AbstractDungeon.actionManager.addToBottom(new DrawCardAction(player, 1));
                handleRationalDivisor(player);
            }
            if (isMul) {
                VincentBuffs.triggeredMultipleThisTurn = true;
                AbstractDungeon.actionManager.addToBottom(new GainEnergyAction(1));
                handleRationalMultiple(player);
            }
            if (VincentBuffs.pendingNextCardDivisorDraw) {
                if (isDiv) {
                    AbstractDungeon.actionManager.addToBottom(new DrawCardAction(player, 1));
                }
                VincentBuffs.pendingNextCardDivisorDraw = false;
            }
            // 黄房子里的黄金尺：理性下每回合首次触发约数或倍数，获得 4 点格挡（同时满足也只触发一次）。
            if ((isDiv || isMul) && !VincentBuffs.goldenRulerTriggeredThisTurn
                    && player.hasRelic(GoldenRulerRelic.ID)) {
                VincentBuffs.goldenRulerTriggeredThisTurn = true;
                player.getRelic(GoldenRulerRelic.ID).flash();
                AbstractDungeon.actionManager.addToBottom(new GainBlockAction(player, player, 4));
            }
            ctx.chainTriggered = isDiv || isMul;
        }

        PLAY_STACK.push(ctx);
    }

    private static void handleRationalDivisor(AbstractPlayer p) {
        if (!VincentBuffs.firstDivisorUsed) {
            VincentBuffs.firstDivisorUsed = true;
            if (VincentBuffs.concentricRings > 0) {
                int block = VincentBuffs.concentricRings >= 2 ? 6 : 4;
                AbstractDungeon.actionManager.addToBottom(new GainBlockAction(p, p, block));
            }
            if (VincentBuffs.inverseLight > 0) {
                int dmg = VincentBuffs.inverseLight >= 2 ? 6 : 4;
                damageAllEnemies(p, dmg);
            }
        }
    }

    private static void handleRationalMultiple(AbstractPlayer p) {
        if (!VincentBuffs.firstMultipleUsed) {
            VincentBuffs.firstMultipleUsed = true;
            if (VincentBuffs.goldenComposition > 0) {
                int block = VincentBuffs.goldenComposition >= 2 ? 5 : 3;
                AbstractDungeon.actionManager.addToBottom(new GainBlockAction(p, p, block));
            }
        }
        if (VincentBuffs.infiniteFractal > 0) {
            int dmg = VincentBuffs.infiniteFractal >= 2 ? 8 : 5;
            AbstractDungeon.effectList.add(new ShowCardAndAddToHandEffect(new FractalAfterimage(dmg)));
        }
    }

    private static void handleFrenzyAttack(AbstractPlayer p, AbstractMonster target) {
        if (!VincentBuffs.firstAttackUsed) {
            VincentBuffs.firstAttackUsed = true;
            if (VincentBuffs.goldenComposition > 0) {
                int block = VincentBuffs.goldenComposition >= 2 ? 3 : 2;
                AbstractDungeon.actionManager.addToBottom(new GainBlockAction(p, p, block));
            }
            if (VincentBuffs.studioLamp > 0) {
                int draw = VincentBuffs.studioLamp >= 2 ? 2 : 1;
                AbstractDungeon.actionManager.addToBottom(new DrawCardAction(p, draw));
            }
            if (VincentBuffs.ignitionThreshold > 0) {
                int dmg = VincentBuffs.ignitionThreshold >= 2 ? 6 : 4;
                dealExtraDamage(p, target, dmg);
            }
            if (VincentBuffs.inverseLight > 0) {
                int dmg = VincentBuffs.inverseLight >= 2 ? 8 : 6;
                damageAllEnemies(p, dmg);
            }
            if (VincentBuffs.axiomEye > 0) {
                int dmg = VincentBuffs.axiomEye >= 2 ? 9 : 6;
                dealExtraDamage(p, target, dmg);
            }
        }
        if (VincentBuffs.everBurningStudio > 0) {
            int max = VincentBuffs.everBurningStudio >= 2 ? 2 : 1;
            if (VincentBuffs.everBurningUsed < max) {
                VincentBuffs.everBurningUsed++;
                AbstractDungeon.actionManager.addToBottom(new GainEnergyAction(1));
            }
        }
        if (VincentBuffs.infiniteFractal > 0) {
            int max = VincentBuffs.infiniteFractal >= 2 ? 2 : 1;
            if (VincentBuffs.fractalFrenzyUsed < max) {
                VincentBuffs.fractalFrenzyUsed++;
                int dmg = VincentBuffs.infiniteFractal >= 2 ? 8 : 5;
                AbstractDungeon.effectList.add(new ShowCardAndAddToHandEffect(new FractalAfterimage(dmg)));
            }
        }
    }

    private static void handleFrenzySkill(AbstractPlayer p) {
        if (!VincentBuffs.firstSkillUsed) {
            VincentBuffs.firstSkillUsed = true;
            if (VincentBuffs.concentricRings > 0) {
                int block = VincentBuffs.concentricRings >= 2 ? 3 : 2;
                AbstractDungeon.actionManager.addToBottom(new GainBlockAction(p, p, block));
            }
        }
    }

    public static void dealExtraDamage(AbstractPlayer p, AbstractMonster target, int dmg) {
        AbstractMonster t = (target != null && !target.isDeadOrEscaped()) ? target : firstAliveMonster();
        if (t != null && dmg > 0) {
            AbstractDungeon.actionManager.addToBottom(new DamageAction(t,
                    new DamageInfo(p, dmg, DamageInfo.DamageType.NORMAL),
                    AbstractGameAction.AttackEffect.SLASH_DIAGONAL));
        }
    }

    public static void damageAllEnemies(AbstractPlayer p, int dmg) {
        if (AbstractDungeon.getMonsters() == null) {
            return;
        }
        for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
            if (mo != null && !mo.isDeadOrEscaped()) {
                AbstractDungeon.actionManager.addToBottom(new DamageAction(mo,
                        new DamageInfo(p, dmg, DamageInfo.DamageType.NORMAL),
                        AbstractGameAction.AttackEffect.SLASH_HORIZONTAL));
            }
        }
    }

    public static AbstractMonster firstAliveMonster() {
        if (AbstractDungeon.getMonsters() == null) {
            return null;
        }
        for (AbstractMonster mo : AbstractDungeon.getMonsters().monsters) {
            if (mo != null && !mo.isDeadOrEscaped()) {
                return mo;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 出牌后钩子
    // ------------------------------------------------------------------

    /**
     * 出牌后（AbstractPlayer.useCard Postfix）：
     * 用旧 X 判定后的结果更新失控计数与 X；卡牌自身已切换状态时跳过通用记账。
     */
    public static void afterCardPlayed(AbstractPlayer player, AbstractCard card, AbstractMonster target) {
        if (!(player instanceof Vincent) || card == null || PLAY_STACK.isEmpty()) {
            return;
        }
        PlayContext ctx = PLAY_STACK.pop();
        if (ctx.restoreExhaust && ctx.card != null) {
            // UseCardAction 已在 useCard 返回前按“不消耗”创建；恢复牌本身的消耗属性供下次出牌使用。
            ctx.card.exhaust = true;
        }

        // 黄房子：只重复下一张牌的效果，不重复付费、扣血、消耗或额外出牌流程。
        if (ctx.doubleNext) {
            if (card instanceof AbstractVincentCard) {
                AbstractVincentCard vc = (AbstractVincentCard) card;
                if (ctx.wasFrenzy) {
                    vc.useFrenzy(player, target);
                } else {
                    vc.useRational(player, target);
                }
            } else {
                card.use(player, target);
            }
        }

        // 断弦圆规：下一张攻击牌额外造成 3 点伤害（放在攻击牌自身动作之后结算）。
        if (ctx.brokenCompassHit) {
            if (player.hasRelic(BrokenCompassRelic.ID)) {
                player.getRelic(BrokenCompassRelic.ID).flash();
            }
            dealExtraDamage(player, target, 3);
        }

        if (card.type == AbstractCard.CardType.ATTACK) {
            VincentBuffs.attacksPlayedThisTurn++;
        } else if (card.type == AbstractCard.CardType.SKILL) {
            VincentBuffs.skillsPlayedThisTurn++;
        }

        // 卡牌效果内已调用 enterFrenzy()/switchToRational()：状态切换方法已处理计数与 X。
        if (frenzy != ctx.wasFrenzy) {
            VincentBuffs.pendingBrokenAdd = 0;
            VincentBuffs.forceBrokenZeroAfterPlay = false;
            syncNumberDisplay();
            return;
        }
        // 狂热态：号数体系不生效，不累计失控，也不更新 X。
        if (ctx.wasFrenzy) {
            VincentBuffs.pendingBrokenAdd = 0;
            VincentBuffs.forceBrokenZeroAfterPlay = false;
            syncNumberDisplay();
            return;
        }

        if (ctx.chainTriggered) {
            broken = 0;
        } else {
            broken++;
        }
        if (VincentBuffs.pendingBrokenAdd != 0) {
            broken = Math.max(0, broken + VincentBuffs.pendingBrokenAdd);
            VincentBuffs.pendingBrokenAdd = 0;
        }
        if (VincentBuffs.forceBrokenZeroAfterPlay) {
            broken = 0;
            VincentBuffs.forceBrokenZeroAfterPlay = false;
        }

        if (broken >= getFrenzyThreshold()) {
            enterFrenzy();
            return;
        }

        int number = getCardNumber(card);
        if (number > 0) {
            x = wrapNumber(number);
        }
        syncNumberDisplay();
    }
}
