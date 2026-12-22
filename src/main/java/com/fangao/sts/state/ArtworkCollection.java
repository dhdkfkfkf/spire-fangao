package com.fangao.sts.state;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 本局著作牌收藏（每池最多 3 张，六个池互不影响）。
 * 每条记录保存 cardID 与该作品是否已升级；独立的局内存档字段在后续里程碑接入。
 */
public final class ArtworkCollection {

    public static final int MAX_PER_POOL = 3;

    public static final class Entry {
        public final String cardId;
        public boolean upgraded;

        public Entry(String cardId, boolean upgraded) {
            this.cardId = cardId;
            this.upgraded = upgraded;
        }
    }

    private static final Map<ArtworkPool, List<Entry>> POOLS = new EnumMap<>(ArtworkPool.class);

    static {
        reset();
    }

    private ArtworkCollection() {
    }

    public static void reset() {
        for (ArtworkPool pool : ArtworkPool.values()) {
            POOLS.put(pool, new ArrayList<Entry>());
        }
    }

    public static List<Entry> get(ArtworkPool pool) {
        List<Entry> list = POOLS.get(pool);
        if (list == null) {
            list = new ArrayList<Entry>();
            POOLS.put(pool, list);
        }
        return list;
    }

    public static int size(ArtworkPool pool) {
        return get(pool).size();
    }

    public static boolean isFull(ArtworkPool pool) {
        return get(pool).size() >= MAX_PER_POOL;
    }

    public static boolean contains(ArtworkPool pool, String cardId) {
        for (Entry e : get(pool)) {
            if (e.cardId.equals(cardId)) {
                return true;
            }
        }
        return false;
    }

    /** 未满时直接收录；已满或重复返回 false（第四张的替换流程另行处理）。 */
    public static boolean add(ArtworkPool pool, String cardId, boolean upgraded) {
        List<Entry> list = get(pool);
        if (list.size() >= MAX_PER_POOL || contains(pool, cardId)) {
            return false;
        }
        list.add(new Entry(cardId, upgraded));
        return true;
    }

    public static void remove(ArtworkPool pool, String cardId) {
        List<Entry> list = get(pool);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).cardId.equals(cardId)) {
                list.remove(i);
                return;
            }
        }
    }
}
