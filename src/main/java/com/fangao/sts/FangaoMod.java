package com.fangao.sts;

import basemod.BaseMod;
import basemod.ModLabeledToggleButton;
import basemod.ModPanel;
import basemod.helpers.KeywordColorInfo;
import basemod.interfaces.AddAudioSubscriber;
import basemod.interfaces.EditCardsSubscriber;
import basemod.interfaces.EditKeywordsSubscriber;
import basemod.interfaces.EditCharactersSubscriber;
import basemod.interfaces.EditRelicsSubscriber;
import basemod.interfaces.EditStringsSubscriber;
import basemod.interfaces.PostInitializeSubscriber;
import basemod.interfaces.StartGameSubscriber;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.evacipated.cardcrawl.mod.stslib.Keyword;
import com.evacipated.cardcrawl.modthespire.lib.SpireInitializer;
import com.fangao.sts.cards.derived.FractalAfterimage;
import com.fangao.sts.cards.derived.SketchDraft;
import com.fangao.sts.cards.normal.CommonAttacks;
import com.fangao.sts.cards.normal.CommonPowers;
import com.fangao.sts.cards.normal.CommonSkills;
import com.fangao.sts.cards.normal.RareAttacks;
import com.fangao.sts.cards.normal.RarePowers;
import com.fangao.sts.cards.normal.RareSkills;
import com.fangao.sts.cards.normal.UncommonAttacks;
import com.fangao.sts.cards.normal.UncommonPowers;
import com.fangao.sts.cards.normal.UncommonSkills;
import com.fangao.sts.cards.starter.GoldenRatio;
import com.fangao.sts.cards.starter.RoughStroke;
import com.fangao.sts.cards.starter.SketchDefense;
import com.fangao.sts.cards.starter.SpatulaTuning;
import com.fangao.sts.cards.switchcards.BlankBreath;
import com.fangao.sts.cards.switchcards.BlankStopBleed;
import com.fangao.sts.cards.switchcards.DualTrackSwitch;
import com.fangao.sts.cards.switchcards.EmotionalFlood;
import com.fangao.sts.cards.switchcards.FinishingBlow;
import com.fangao.sts.cards.switchcards.TrimEdge;
import com.fangao.sts.characters.Vincent;
import com.fangao.sts.characters.VincentEnums;
import com.fangao.sts.events.YellowHouseManuscriptEvent;
import com.fangao.sts.relics.BrokenCompassRelic;
import com.fangao.sts.relics.GoldenRulerRelic;
import com.fangao.sts.relics.RangingMonocleRelic;
import com.fangao.sts.relics.SaintRemyEaselRelic;
import com.fangao.sts.relics.StarryPaletteBoxRelic;
import com.fangao.sts.relics.WashJarRelic;
import com.fangao.sts.state.ArtworkCollection;
import com.fangao.sts.state.ArtworkRegistry;
import com.fangao.sts.state.ArtworkReplacementHandler;
import com.fangao.sts.state.FangaoConfig;
import com.fangao.sts.state.FangaoSave;
import com.fangao.sts.state.VincentTurnStartSubscriber;
import com.fangao.sts.ui.FangaoToast;
import com.fangao.sts.ui.FrenzyScreenFx;
import com.fangao.sts.ui.PaletteButton;
import com.fangao.sts.ui.PalettePreview;
import com.google.gson.Gson;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.localization.CardStrings;
import com.megacrit.cardcrawl.localization.CharacterStrings;
import com.megacrit.cardcrawl.localization.EventStrings;
import com.megacrit.cardcrawl.localization.RelicStrings;
import com.megacrit.cardcrawl.localization.UIStrings;

/**
 * 模组入口：注册角色、卡牌、遗物与本地化文本。
 */
@SpireInitializer
public class FangaoMod implements
        EditCharactersSubscriber,
        EditCardsSubscriber,
        EditRelicsSubscriber,
        EditStringsSubscriber,
        EditKeywordsSubscriber,
        PostInitializeSubscriber,
        StartGameSubscriber,
        AddAudioSubscriber {

    public static final String MOD_ID = "fangao";
    public static final Color CHARACTER_COLOR = new Color(0.92F, 0.74F, 0.24F, 1.0F);

    private static final String ATTACK_S_ART = makeImagePath("cardui/bg_attack_512.png");
    private static final String SKILL_S_ART = makeImagePath("cardui/bg_skill_512.png");
    private static final String POWER_S_ART = makeImagePath("cardui/bg_power_512.png");
    private static final String CARD_ENERGY_S = makeImagePath("cardui/card_orb.png");
    private static final String ATTACK_L_ART = makeImagePath("cardui/bg_attack_1024.png");
    private static final String SKILL_L_ART = makeImagePath("cardui/bg_skill_1024.png");
    private static final String POWER_L_ART = makeImagePath("cardui/bg_power_1024.png");
    private static final String CARD_ENERGY_L = makeImagePath("cardui/big_orb.png");
    private static final String CARD_ENERGY_SMALL = makeImagePath("cardui/small_orb.png");

    private static final String CHARSELECT_BUTTON = makeImagePath("charSelect/charButton.png");
    private static final String CHARSELECT_PORTRAIT = makeImagePath("charSelect/charBG.png");

    public FangaoMod() {
        FangaoConfig.load();
        BaseMod.subscribe(this);
        BaseMod.subscribe(new PaletteButton());
        BaseMod.subscribe(new PalettePreview());
        BaseMod.subscribe(new FrenzyScreenFx());
        BaseMod.subscribe(new FangaoToast());
        BaseMod.subscribe(new VincentTurnStartSubscriber());
        BaseMod.subscribe(new ArtworkReplacementHandler());
        BaseMod.addSaveField("fangao_collection", new FangaoSave());
        BaseMod.addColor(VincentEnums.VINCENT_COLOR,
                CHARACTER_COLOR,
                ATTACK_S_ART, SKILL_S_ART, POWER_S_ART, CARD_ENERGY_S,
                ATTACK_L_ART, SKILL_L_ART, POWER_L_ART,
                CARD_ENERGY_L, CARD_ENERGY_SMALL);
    }

    public static void initialize() {
        new FangaoMod();
    }

    public static String makeID(String id) {
        return MOD_ID + ":" + id;
    }

    public static String makePath(String resourcePath) {
        return MOD_ID + "Resources/" + resourcePath;
    }

    public static String makeImagePath(String resourcePath) {
        return makePath("images/" + resourcePath);
    }

    public static String makeCardPath(String resourcePath) {
        return makeImagePath("cards/" + resourcePath);
    }

    public static String makeRelicPath(String resourcePath) {
        return makeImagePath("relics/" + resourcePath);
    }

    public static String makeCharacterPath(String resourcePath) {
        return makeImagePath("char/" + resourcePath);
    }

    @Override
    public void receiveEditCharacters() {
        BaseMod.addCharacter(
                new Vincent(Vincent.NAMES[0], VincentEnums.VINCENT),
                CHARSELECT_BUTTON,
                CHARSELECT_PORTRAIT,
                VincentEnums.VINCENT);
    }

    @Override
    public void receiveEditCards() {
        for (AbstractCard c : RoughStroke.createAll()) {
            BaseMod.addCard(c);
        }
        for (AbstractCard c : SketchDefense.createAll()) {
            BaseMod.addCard(c);
        }
        BaseMod.addCard(new GoldenRatio());
        BaseMod.addCard(new SpatulaTuning());
        BaseMod.addCard(new SketchDraft(1));

        // 24 张著作牌（SPECIAL 稀有度，不进普通奖励池；通过调色盘 / 收藏调用）。
        for (AbstractCard c : ArtworkRegistry.createAll()) {
            BaseMod.addCard(c);
        }

        // 状态切换与改号相关普通牌。
        BaseMod.addCard(new TrimEdge());
        BaseMod.addCard(new EmotionalFlood());
        BaseMod.addCard(new FinishingBlow());
        BaseMod.addCard(new DualTrackSwitch());
        BaseMod.addCard(new BlankBreath());
        BaseMod.addCard(new BlankStopBleed());
        BaseMod.addCard(new FractalAfterimage());

        // ---- Common ----
        BaseMod.addCard(new CommonAttacks.RulerStrike());
        BaseMod.addCard(new CommonAttacks.ToleranceCleave());
        BaseMod.addCard(new CommonAttacks.DivisionPierce());
        BaseMod.addCard(new CommonAttacks.TickCombo());
        BaseMod.addCard(new CommonAttacks.CharcoalJab());
        BaseMod.addCard(new CommonAttacks.BlurredStrike());
        BaseMod.addCard(new CommonAttacks.ScorchSweep());
        BaseMod.addCard(new CommonAttacks.SymmetricSlash());
        BaseMod.addCard(new CommonAttacks.RemainderStrike());
        BaseMod.addCard(new CommonAttacks.OverloadThrust());
        BaseMod.addCard(new CommonAttacks.DraftSwing());
        BaseMod.addCard(new CommonSkills.GridShield());
        BaseMod.addCard(new CommonSkills.BaseCalibration());
        BaseMod.addCard(new CommonSkills.InkSample());
        BaseMod.addCard(new CommonSkills.BrushWash());
        BaseMod.addCard(new CommonSkills.ProjectionBarrier());
        BaseMod.addCard(new CommonSkills.EchoGuard());
        BaseMod.addCard(new CommonSkills.SealStopLoss());
        BaseMod.addCard(new CommonSkills.FinalBreath());
        BaseMod.addCard(new CommonSkills.PerspectiveSwap());
        BaseMod.addCard(new CommonSkills.ZeroReset());
        BaseMod.addCard(new CommonPowers.GoldenComposition());
        BaseMod.addCard(new CommonPowers.StudioLamp());

        // ---- Uncommon ----
        BaseMod.addCard(new UncommonAttacks.FactorStrangle());
        BaseMod.addCard(new UncommonAttacks.FrequencyCannon());
        BaseMod.addCard(new UncommonAttacks.CrossSection());
        BaseMod.addCard(new UncommonAttacks.PrimeRift());
        BaseMod.addCard(new UncommonAttacks.HueSlash());
        BaseMod.addCard(new UncommonAttacks.VortexRaid());
        BaseMod.addCard(new UncommonAttacks.DiagonalCleave());
        BaseMod.addCard(new UncommonAttacks.ScrapFlurry());
        BaseMod.addCard(new UncommonAttacks.ChainBreakExecution());
        BaseMod.addCard(new UncommonSkills.ModulusRedirect());
        BaseMod.addCard(new UncommonSkills.CommonSupply());
        BaseMod.addCard(new UncommonSkills.FrameRecycle());
        BaseMod.addCard(new UncommonSkills.TuningAmplifier());
        BaseMod.addCard(new UncommonSkills.SymmetricGuard());
        BaseMod.addCard(new UncommonSkills.PhaseShuffle());
        BaseMod.addCard(new UncommonSkills.EmberRenewal());
        BaseMod.addCard(new UncommonSkills.GridLockdown());
        BaseMod.addCard(new UncommonSkills.CanvasFold());
        BaseMod.addCard(new UncommonPowers.ConcentricRings());
        BaseMod.addCard(new UncommonPowers.PigmentPrecipitation());
        BaseMod.addCard(new UncommonPowers.IgnitionThreshold());
        BaseMod.addCard(new UncommonPowers.MaterialReuse());
        BaseMod.addCard(new UncommonPowers.InverseLight());

        // ---- Rare ----
        BaseMod.addCard(new RareAttacks.StarMoonFinale());
        BaseMod.addCard(new RareAttacks.OverlimitDeconstruct());
        BaseMod.addCard(new RareAttacks.AbsoluteDivision());
        BaseMod.addCard(new RareAttacks.SacrificialScroll());
        BaseMod.addCard(new RareAttacks.AbyssVortex());
        BaseMod.addCard(new RareAttacks.FinalExecution());
        BaseMod.addCard(new RareSkills.FullSpectrumRepaint());
        BaseMod.addCard(new RareSkills.TimeWhitespace());
        BaseMod.addCard(new RareSkills.MyriadReset());
        BaseMod.addCard(new RareSkills.CrazyResonance());
        BaseMod.addCard(new RareSkills.GeometrySanctuary());
        BaseMod.addCard(new RarePowers.InfiniteFractal());
        BaseMod.addCard(new RarePowers.SelfPortraitEngraving());
        BaseMod.addCard(new RarePowers.LossOfControlResonance());
        BaseMod.addCard(new RarePowers.AxiomEye());
        BaseMod.addCard(new RarePowers.EverBurningStudio());
    }

    @Override
    public void receiveEditRelics() {
        // 本版本 BaseMod 的自定义遗物池注册链路有坑，统一用 SHARED 注册再靠 canSpawn() 做角色隔离。
        BaseMod.addRelic(new GoldenRulerRelic(), basemod.helpers.RelicType.SHARED);
        BaseMod.addRelic(new BrokenCompassRelic(), basemod.helpers.RelicType.SHARED);
        BaseMod.addRelic(new WashJarRelic(), basemod.helpers.RelicType.SHARED);
        BaseMod.addRelic(new RangingMonocleRelic(), basemod.helpers.RelicType.SHARED);
        BaseMod.addRelic(new SaintRemyEaselRelic(), basemod.helpers.RelicType.SHARED);
        BaseMod.addRelic(new StarryPaletteBoxRelic(), basemod.helpers.RelicType.SHARED);
    }

    @Override
    public void receiveEditStrings() {
        String lang = getLangString();
        BaseMod.loadCustomStringsFile(CharacterStrings.class,
                makePath("localization/" + lang + "/CharacterStrings.json"));
        BaseMod.loadCustomStringsFile(CardStrings.class,
                makePath("localization/" + lang + "/CardStrings.json"));
        BaseMod.loadCustomStringsFile(RelicStrings.class,
                makePath("localization/" + lang + "/RelicStrings.json"));
        BaseMod.loadCustomStringsFile(EventStrings.class,
                makePath("localization/" + lang + "/EventStrings.json"));
        BaseMod.loadCustomStringsFile(UIStrings.class,
                makePath("localization/" + lang + "/UIStrings.json"));
    }

    @Override
    public void receiveEditKeywords() {
        registerKeywords("zhs");
        registerKeywords("eng");
    }

    private static void registerKeywords(String lang) {
        String path = makePath("localization/" + lang + "/KeywordStrings.json");
        String json = Gdx.files.internal(path).readString("UTF-8");
        Keyword[] keywords = new Gson().fromJson(json, Keyword[].class);
        if (keywords == null) {
            return;
        }
        for (Keyword k : keywords) {
            if (k == null || k.PROPER_NAME == null || k.NAMES == null || k.NAMES.length == 0) {
                continue;
            }
            KeywordColorInfo info = new KeywordColorInfo();
            info.color = keywordColor(k.PROPER_NAME);
            BaseMod.addKeyword(MOD_ID, k.PROPER_NAME, k.NAMES, k.DESCRIPTION, info);
        }
    }

    private static Color keywordColor(String properName) {
        if ("红".equals(properName) || "Red".equalsIgnoreCase(properName)) {
            return new Color(0.72F, 0.16F, 0.12F, 1.0F);
        }
        if ("黄".equals(properName) || "Yellow".equalsIgnoreCase(properName)) {
            return new Color(0.60F, 0.41F, 0.07F, 1.0F);
        }
        if ("蓝".equals(properName) || "Blue".equalsIgnoreCase(properName)) {
            return new Color(0.13F, 0.29F, 0.58F, 1.0F);
        }
        if ("理性".equals(properName) || "Reason".equalsIgnoreCase(properName)) {
            return new Color(0.16F, 0.34F, 0.56F, 1.0F);
        }
        if ("狂热".equals(properName) || "Frenzy".equalsIgnoreCase(properName)) {
            return new Color(0.72F, 0.24F, 0.12F, 1.0F);
        }
        if ("号数".equals(properName) || "Number".equalsIgnoreCase(properName)) {
            return new Color(0.50F, 0.32F, 0.08F, 1.0F);
        }
        if ("色相".equals(properName) || "Hue".equalsIgnoreCase(properName)) {
            return new Color(0.42F, 0.22F, 0.48F, 1.0F);
        }
        if ("约数".equals(properName) || "Divisor".equalsIgnoreCase(properName)) {
            return new Color(0.08F, 0.40F, 0.38F, 1.0F);
        }
        if ("倍数".equals(properName) || "Multiple".equalsIgnoreCase(properName)) {
            return new Color(0.56F, 0.30F, 0.08F, 1.0F);
        }
        if ("失控计数".equals(properName) || "Loss of Control".equalsIgnoreCase(properName)) {
            return new Color(0.55F, 0.10F, 0.10F, 1.0F);
        }
        if ("调色盘".equals(properName) || "Palette".equalsIgnoreCase(properName)) {
            return new Color(0.45F, 0.27F, 0.06F, 1.0F);
        }
        if ("著作牌".equals(properName) || "Artwork".equalsIgnoreCase(properName)) {
            return new Color(0.36F, 0.20F, 0.40F, 1.0F);
        }
        if ("消耗堆".equals(properName) || "Exhaust Pile".equalsIgnoreCase(properName)) {
            return new Color(0.30F, 0.26F, 0.34F, 1.0F);
        }
        if ("质数".equals(properName) || "Prime Number".equalsIgnoreCase(properName)) {
            return new Color(0.18F, 0.38F, 0.22F, 1.0F);
        }
        if ("奇数".equals(properName) || "Odd Number".equalsIgnoreCase(properName)) {
            return new Color(0.34F, 0.28F, 0.42F, 1.0F);
        }
        if ("偶数".equals(properName) || "Even Number".equalsIgnoreCase(properName)) {
            return new Color(0.34F, 0.28F, 0.42F, 1.0F);
        }
        if ("返能".equals(properName)) {
            return new Color(0.12F, 0.38F, 0.42F, 1.0F);
        }
        if ("分形残影".equals(properName) || "Fractal Afterimage".equalsIgnoreCase(properName)) {
            return new Color(0.36F, 0.20F, 0.40F, 1.0F);
        }
        if ("红红池".equals(properName) || "Red-Red Pool".equalsIgnoreCase(properName)) {
            return new Color(0.62F, 0.15F, 0.12F, 1.0F);
        }
        if ("黄黄池".equals(properName) || "Yellow-Yellow Pool".equalsIgnoreCase(properName)) {
            return new Color(0.55F, 0.36F, 0.06F, 1.0F);
        }
        if ("蓝蓝池".equals(properName) || "Blue-Blue Pool".equalsIgnoreCase(properName)) {
            return new Color(0.12F, 0.28F, 0.56F, 1.0F);
        }
        if ("红黄池".equals(properName) || "Red-Yellow Pool".equalsIgnoreCase(properName)) {
            return new Color(0.62F, 0.30F, 0.07F, 1.0F);
        }
        if ("黄蓝池".equals(properName) || "Yellow-Blue Pool".equalsIgnoreCase(properName)) {
            return new Color(0.08F, 0.38F, 0.36F, 1.0F);
        }
        if ("红蓝池".equals(properName) || "Red-Blue Pool".equalsIgnoreCase(properName)) {
            return new Color(0.40F, 0.20F, 0.46F, 1.0F);
        }
        return new Color(0.19F, 0.12F, 0.08F, 1.0F);
    }

    @Override
    public void receiveAddAudio() {
        com.fangao.sts.util.FangaoAudio.registerAll();
    }

    @Override
    public void receivePostInitialize() {
        // 预热图鉴/战斗都会用到的专属字体与号数贴图，避免渲染中途加载纹理或生成字形。
        com.fangao.sts.ui.VincentNumbers.preload();
        com.fangao.sts.ui.VincentFonts.preload();
        com.fangao.sts.patches.VincentCardTypePatch.preload();
        // Mods 菜单中的梵高模组设置页。
        ModPanel panel = new ModPanel();
        String handLiftLabel = Settings.language == Settings.GameLanguage.ZHS
                ? "启用手牌上移（战斗内抬高梵高手牌，使卡面底部与号数完整露出）"
                : "Enable Hand Lift (raise Vincent's hand in combat so card bottoms and numbers are fully visible)";
        ModLabeledToggleButton handLiftToggle = new ModLabeledToggleButton(
                handLiftLabel, 400.0F, 700.0F, Color.WHITE, FontHelper.charDescFont,
                FangaoConfig.isHandLiftEnabled(), panel,
                text -> { },
                button -> {
                    FangaoConfig.setHandLiftEnabled(button.enabled);
                    try {
                        if (AbstractDungeon.player != null && AbstractDungeon.player.hand != null) {
                            AbstractDungeon.player.hand.refreshHandLayout();
                        }
                    } catch (Throwable ignored) {
                    }
                });
        panel.addUIElement(handLiftToggle);
        BaseMod.registerModBadge(
                ImageMaster.loadImage(FangaoMod.makeImagePath("ui/mod_badge.png")),
                Settings.language == Settings.GameLanguage.ZHS ? "数学家梵高" : "Mathematician Van Gogh",
                "dhdkfkfkf",
                Settings.language == Settings.GameLanguage.ZHS
                        ? "角色 Mod：理性与狂热、号数推演与色相调色。"
                        : "Character mod: Rational and Frenzy, number deduction, and hue mixing.",
                panel);
        // 梵高专属事件「黄房子里的算稿」：第 1~2 层问号房，具体楼层由 spawnCondition 判定。
        BaseMod.addEvent(new basemod.eventUtil.AddEventParams.Builder(
                YellowHouseManuscriptEvent.ID, YellowHouseManuscriptEvent.class)
                .playerClass(VincentEnums.VINCENT)
                .dungeonIDs("Exordium")
                .create());
    }

    @Override
    public void receiveStartGame() {
        // 读档时 onLoadRaw 可能先于/晚于本回调执行：若本次是读档恢复，则不要清空刚恢复的收藏。
        if (FangaoSave.loadedFromSave) {
            FangaoSave.loadedFromSave = false;
        } else {
            ArtworkCollection.reset();
            FangaoSave.resetPending();
        }
        FangaoToast.reset();
    }

    private static String getLangString() {
        if (Settings.language == Settings.GameLanguage.ZHS) {
            return "zhs";
        }
        return "eng";
    }
}
