package com.fangao.sts.state;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;
import com.fangao.sts.FangaoMod;

import java.util.Properties;

/** 梵高模组的可配置项（Mods 菜单中的设置页）。 */
public final class FangaoConfig {

    private static final String FILE = "fangaoConfig";
    private static final String HAND_LIFT_ENABLED = "handLiftEnabled";

    private static SpireConfig config;
    private static boolean handLiftEnabled = false;

    private FangaoConfig() {
    }

    public static void load() {
        try {
            Properties defaults = new Properties();
            defaults.setProperty(HAND_LIFT_ENABLED, "false");
            config = new SpireConfig(FangaoMod.MOD_ID, FILE, defaults);
            handLiftEnabled = config.getBool(HAND_LIFT_ENABLED);
        } catch (Exception e) {
            config = null;
            handLiftEnabled = false;
        }
    }

    public static boolean isHandLiftEnabled() {
        return handLiftEnabled;
    }

    public static void setHandLiftEnabled(boolean value) {
        handLiftEnabled = value;
        if (config == null) {
            return;
        }
        try {
            config.setBool(HAND_LIFT_ENABLED, value);
            config.save();
        } catch (Exception ignored) {
            // 保存失败只影响下次启动的默认值。
        }
    }
}
