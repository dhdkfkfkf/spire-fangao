package com.fangao.sts.characters;

import basemod.abstracts.CustomPlayer;
import basemod.animations.SpineAnimation;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.esotericsoftware.spine.AnimationState;
import com.esotericsoftware.spine.Skin;
import com.fangao.sts.FangaoMod;
import com.fangao.sts.cards.starter.GoldenRatio;
import com.fangao.sts.cards.starter.RoughStroke;
import com.fangao.sts.cards.starter.SketchDefense;
import com.fangao.sts.cards.starter.SpatulaTuning;
import com.fangao.sts.relics.GoldenRulerRelic;
import com.fangao.sts.state.VincentState;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.EnergyManager;
import com.megacrit.cardcrawl.cutscenes.CutscenePanel;
import com.megacrit.cardcrawl.helpers.CardLibrary;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.localization.CharacterStrings;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.screens.CharSelectInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 数学家梵高（文森特·梵高 / Vincent van Gogh）。
 * 理性态按号数构图，狂热态按色相混调。
 */
public class Vincent extends CustomPlayer {

    public static final String CHAR_ID = FangaoMod.makeID("Vincent");
    public static final CharacterStrings strings = CardCrawlGame.languagePack.getCharacterString(CHAR_ID);
    public static final String[] NAMES = strings.NAMES;
    public static final String[] TEXT = strings.TEXT;

    public static final int STARTING_HP = 75;
    public static final int MAX_HP = 75;
    public static final int STARTING_GOLD = 99;
    public static final int CARD_DRAW = 5;
    public static final int ENERGY_PER_TURN = 3;

    private static final String SHOULDER_1 = FangaoMod.makeCharacterPath("mainChar/shoulder.png");
    private static final String SHOULDER_2 = FangaoMod.makeCharacterPath("mainChar/shoulder2.png");
    private static final String CORPSE_IMG = FangaoMod.makeCharacterPath("mainChar/corpse.png");

    private static final String SPINE_ATLAS = FangaoMod.makeCharacterPath("mainChar/spine/vincent.atlas");
    private static final String SPINE_JSON = FangaoMod.makeCharacterPath("mainChar/spine/vincent.json");
    /** JSON 坐标以 832x1216 来源画布计；4.0 使骨架高度落在约 290px。 */
    private static final float SPINE_SCALE = 4.0F;

    private boolean lastSpineFrenzy = false;

    public Vincent(String name, AbstractPlayer.PlayerClass setClass) {
        super(name, setClass,
                new VincentEnergyOrb(),
                new SpineAnimation(SPINE_ATLAS, SPINE_JSON, SPINE_SCALE));

        // 第一个参数必须为 null：AbstractPlayer.initializeClass 在 img != null 时
        // 会把 atlas 置空并改用静态图，导致上面 SpineAnimation 加载的骨架不被渲染。
        initializeClass(
                null,
                SHOULDER_2,
                SHOULDER_1,
                CORPSE_IMG,
                getLoadout(),
                20.0F, -10.0F, 166.0F, 327.0F,
                new EnergyManager(ENERGY_PER_TURN));
        setupSpine();
    }

    private void setupSpine() {
        if (stateData != null) {
            stateData.setMix("Idle", "Attack", 0.12F);
            stateData.setMix("Attack", "Idle", 0.18F);
            stateData.setMix("Idle", "Skill", 0.08F);
            stateData.setMix("Skill", "Idle", 0.15F);
            stateData.setMix("Idle", "Power", 0.10F);
            stateData.setMix("Power", "Idle", 0.18F);
            stateData.setMix("Idle", "Palette", 0.08F);
            stateData.setMix("Palette", "Idle", 0.16F);
            stateData.setMix("Idle", "PaletteFrenzy", 0.08F);
            stateData.setMix("PaletteFrenzy", "Idle", 0.18F);
            stateData.setMix("Idle", "Hit", 0.08F);
            stateData.setMix("Hit", "Idle", 0.20F);
            stateData.setMix("Idle", "Die", 0.10F);
            stateData.setMix("Idle", "SwitchToFrenzy", 0.10F);
            stateData.setMix("SwitchToFrenzy", "Idle", 0.20F);
            stateData.setMix("Idle", "SwitchToRational", 0.10F);
            stateData.setMix("SwitchToRational", "Idle", 0.20F);
        }
        syncSpineSkin(true);
        if (state != null && skeleton != null && skeleton.getData().findAnimation("Idle") != null) {
            AnimationState.TrackEntry e = state.setAnimation(0, "Idle", true);
            e.setTime(e.getEndTime() * MathUtils.random());
        }
    }

    /** 按理性 / 狂热切换骨架 Skin；后续替换 frenzy 区域贴图即可直接生效。 */
    private void syncSpineSkin(boolean force) {
        if (skeleton == null) {
            return;
        }
        boolean frenzy = VincentState.isFrenzy();
        if (!force && frenzy == lastSpineFrenzy) {
            return;
        }
        lastSpineFrenzy = frenzy;
        Skin skin = skeleton.getData().findSkin(frenzy ? "frenzy" : "rational");
        if (skin != null) {
            skeleton.setSkin(skin);
            skeleton.setSlotsToSetupPose();
        }
        if (!force && state != null) {
            String clip = frenzy ? "SwitchToFrenzy" : "SwitchToRational";
            if (skeleton.getData().findAnimation(clip) != null) {
                state.setAnimation(0, clip, false);
                state.addAnimation(0, "Idle", true, 0.0F);
            }
        }
    }

    @Override
    public void renderPlayerImage(SpriteBatch sb) {
        syncSpineSkin(false);
        super.renderPlayerImage(sb);
    }

    /** 调色盘确认选牌时播放：理性/狂热使用不同的骨架动作。 */
    public void playPaletteAnimation() {
        playSpineAnimation(VincentState.isFrenzy() ? "PaletteFrenzy" : "Palette");
    }

    /** 播放一次骨架动画，然后自动回到 Idle。 */
    private void playSpineAnimation(String clipName) {
        if (state == null || skeleton == null) {
            return;
        }
        if (skeleton.getData().findAnimation(clipName) == null) {
            return;
        }
        state.setAnimation(0, clipName, false);
        state.addAnimation(0, "Idle", true, 0.0F);
    }

    @Override
    public void useCard(AbstractCard c, AbstractMonster monster, int energyOnUse) {
        if (c != null) {
            if (c.type == AbstractCard.CardType.ATTACK) {
                playSpineAnimation("Attack");
            } else if (c.type == AbstractCard.CardType.SKILL) {
                playSpineAnimation("Skill");
            } else if (c.type == AbstractCard.CardType.POWER) {
                playSpineAnimation("Power");
            }
        }
        super.useCard(c, monster, energyOnUse);
    }

    @Override
    public void damage(DamageInfo info) {
        super.damage(info);
        if (info != null && info.owner != null && info.type != DamageInfo.DamageType.THORNS
                && info.output > 0) {
            playSpineAnimation("Hit");
        }
    }

    @Override
    public CharSelectInfo getLoadout() {
        return new CharSelectInfo(
                NAMES[0],
                TEXT[0],
                STARTING_HP,
                MAX_HP,
                0,
                STARTING_GOLD,
                CARD_DRAW,
                this,
                getStartingRelics(),
                getStartingDeck(),
                false);
    }

    @Override
    public ArrayList<String> getStartingDeck() {
        ArrayList<String> deck = new ArrayList<>();
        // 粗笔打击 ×4：号数 2 / 3 / 4 / 6 各一张变体。
        for (int number : RoughStroke.NUMBERS) {
            deck.add(RoughStroke.idFor(number));
        }
        // 素描防御 ×4：号数 2 / 3 / 4 / 6 各一张变体。
        for (int number : SketchDefense.NUMBERS) {
            deck.add(SketchDefense.idFor(number));
        }
        deck.add(GoldenRatio.ID);
        deck.add(SpatulaTuning.ID);
        return deck;
    }

    @Override
    public ArrayList<String> getStartingRelics() {
        ArrayList<String> relics = new ArrayList<>();
        relics.add(GoldenRulerRelic.ID);
        return relics;
    }

    @Override
    public ArrayList<AbstractCard> getCardPool(ArrayList<AbstractCard> tmpPool) {
        CardLibrary.addCardsIntoPool(tmpPool, VincentEnums.VINCENT_COLOR);
        return tmpPool;
    }

    @Override
    public AbstractCard.CardColor getCardColor() {
        return VincentEnums.VINCENT_COLOR;
    }

    @Override
    public Color getCardTrailColor() {
        return FangaoMod.CHARACTER_COLOR.cpy();
    }

    @Override
    public Color getCardRenderColor() {
        return FangaoMod.CHARACTER_COLOR.cpy();
    }

    @Override
    public Color getSlashAttackColor() {
        return FangaoMod.CHARACTER_COLOR.cpy();
    }

    @Override
    public BitmapFont getEnergyNumFont() {
        // 狂热态用暖色描边数字，理性态用冷色描边数字。
        return VincentState.isFrenzy() ? FontHelper.energyNumFontRed : FontHelper.energyNumFontBlue;
    }

    @Override
    public String getLocalizedCharacterName() {
        return NAMES[0];
    }

    @Override
    public String getTitle(AbstractPlayer.PlayerClass playerClass) {
        return NAMES[1];
    }

    @Override
    public AbstractCard getStartCardForEvent() {
        return new GoldenRatio();
    }

    @Override
    public AbstractPlayer newInstance() {
        return new Vincent(NAMES[0], chosenClass);
    }

    @Override
    public String getLeaderboardCharacterName() {
        return NAMES[0];
    }

    @Override
    public int getAscensionMaxHPLoss() {
        return 5;
    }

    @Override
    public String getVampireText() {
        return TEXT[2];
    }

    @Override
    public String getCustomModeCharacterButtonSoundKey() {
        return "ATTACK_DAGGER_6";
    }

    @Override
    public void doCharSelectScreenSelectEffect() {
        // 选角音效占位，定稿后替换。
    }

    @Override
    public String getSpireHeartText() {
        return TEXT[1];
    }

    @Override
    public AbstractGameAction.AttackEffect[] getSpireHeartSlashEffect() {
        return new AbstractGameAction.AttackEffect[]{
                AbstractGameAction.AttackEffect.SLASH_DIAGONAL,
                AbstractGameAction.AttackEffect.SLASH_HEAVY,
                AbstractGameAction.AttackEffect.SLASH_VERTICAL,
        };
    }

    // ------------------------------------------------------------------
    // 通关动画（BaseMod CustomPlayer 钩子；缺图时回退原版）
    // 尺寸 1920x1200：1 张背景 + 3 张分镜。
    // ------------------------------------------------------------------
    private static final String CUTSCENE_BG = FangaoMod.makeImagePath("scenes/fangao_bg.jpg");
    private static final String[] CUTSCENE_PANELS = {
            FangaoMod.makeImagePath("scenes/fangao1.png"),
            FangaoMod.makeImagePath("scenes/fangao2.png"),
            FangaoMod.makeImagePath("scenes/fangao3.png"),
    };
    private static final String[] CUTSCENE_SFX = {
            "CARD_SELECT",
            "CARD_DRAW_8",
            "CARD_OBTAIN",
    };

    @Override
    public Texture getCutsceneBg() {
        if (Gdx.files != null && Gdx.files.internal(CUTSCENE_BG).exists()) {
            Texture tex = ImageMaster.loadImage(CUTSCENE_BG);
            if (tex != null) {
                return tex;
            }
        }
        return super.getCutsceneBg();
    }

    @Override
    public List<CutscenePanel> getCutscenePanels() {
        if (Gdx.files == null) {
            return super.getCutscenePanels();
        }
        for (String path : CUTSCENE_PANELS) {
            if (!Gdx.files.internal(path).exists()) {
                return super.getCutscenePanels();
            }
        }
        List<CutscenePanel> panels = new ArrayList<>();
        for (int i = 0; i < CUTSCENE_PANELS.length; i++) {
            panels.add(new CutscenePanel(CUTSCENE_PANELS[i], CUTSCENE_SFX[i]));
        }
        return panels;
    }
}
