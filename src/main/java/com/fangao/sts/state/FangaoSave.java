package com.fangao.sts.state;

import basemod.abstracts.CustomSavableRaw;
import com.google.gson.Gson;
import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 局内存档：保存当前局的著作收藏（每池作品与升级标记）与事件待生效的战斗起始效果。 */
public class FangaoSave implements CustomSavableRaw {

    private static final Gson GSON = new Gson();

    /** onLoadRaw 已恢复过数据时置 true，避免随后的 receiveStartGame 把收藏清空。 */
    public static transient boolean loadedFromSave = false;

    /** 事件「黄房子里的算稿」：下一场战斗的基准号数（0 表示不覆盖默认 6）。 */
    public static int pendingNextBattleX = 0;
    /** 事件「黄房子里的算稿」：下一场战斗开局失控计数（0 表示不额外增加）。 */
    public static int pendingNextBattleBroken = 0;

    public static class EntryData {
        public String cardId;
        public boolean upgraded;
    }

    public static class SaveData {
        public Map<String, List<EntryData>> pools = new LinkedHashMap<>();
        public int pendingNextBattleX = 0;
        public int pendingNextBattleBroken = 0;
    }

    public static void setNextBattleX(int value) {
        pendingNextBattleX = value;
    }

    public static void setNextBattleBroken(int value) {
        pendingNextBattleBroken = Math.max(0, value);
    }

    public static void addNextBattleBroken(int delta) {
        pendingNextBattleBroken = Math.max(0, pendingNextBattleBroken + delta);
    }

    public static void resetPending() {
        pendingNextBattleX = 0;
        pendingNextBattleBroken = 0;
    }

    @Override
    public JsonElement onSaveRaw() {
        SaveData data = new SaveData();
        for (ArtworkPool pool : ArtworkPool.values()) {
            List<EntryData> list = new ArrayList<>();
            for (ArtworkCollection.Entry e : ArtworkCollection.get(pool)) {
                EntryData d = new EntryData();
                d.cardId = e.cardId;
                d.upgraded = e.upgraded;
                list.add(d);
            }
            if (!list.isEmpty()) {
                data.pools.put(pool.name(), list);
            }
        }
        data.pendingNextBattleX = pendingNextBattleX;
        data.pendingNextBattleBroken = pendingNextBattleBroken;
        return GSON.toJsonTree(data);
    }

    @Override
    public void onLoadRaw(JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return;
        }
        try {
            SaveData data = GSON.fromJson(json, SaveData.class);
            ArtworkCollection.reset();
            if (data != null && data.pools != null) {
                for (Map.Entry<String, List<EntryData>> en : data.pools.entrySet()) {
                    ArtworkPool pool;
                    try {
                        pool = ArtworkPool.valueOf(en.getKey());
                    } catch (IllegalArgumentException ex) {
                        continue;
                    }
                    if (en.getValue() == null) {
                        continue;
                    }
                    for (EntryData d : en.getValue()) {
                        if (d != null && d.cardId != null && ArtworkRegistry.isArtwork(d.cardId)) {
                            ArtworkCollection.add(pool, d.cardId, d.upgraded);
                        }
                    }
                }
            }
            pendingNextBattleX = data != null ? data.pendingNextBattleX : 0;
            pendingNextBattleBroken = data != null ? Math.max(0, data.pendingNextBattleBroken) : 0;
            loadedFromSave = true;
        } catch (Exception ignored) {
            // 存档损坏时忽略，保留空收藏。
        }
    }
}
