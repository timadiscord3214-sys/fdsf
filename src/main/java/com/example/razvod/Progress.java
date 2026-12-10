package com.example.razvod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Задания и награды. */
final class Progress {
    private Progress() {}

    static void rollQuests(Wallet w, long day) {
        if (w.questDay == day) return;
        w.questDay = day;
        Random r = new Random(day * 7919L + 13);
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < Data.QUESTS.length; i++) idx.add(i);
        Collections.shuffle(idx, r);
        boolean[] used = new boolean[4];
        int n = 0;
        for (int i : idx) {
            int t = Data.QUESTS[i].type();
            if (used[t]) continue;
            used[t] = true;
            w.quests[n++] = i;
            if (n == 3) break;
        }
        w.qprog = new int[3];
        w.qclaim = new int[3];
        w.markDirty();
    }

    static void quest(Wallet w, int type, int amount) {
        for (int i = 0; i < 3; i++) {
            Data.Quest q = Data.QUESTS[w.quests[i]];
            if (q.type() == type && w.qclaim[i] == 0) w.qprog[i] = Math.min(q.target(), w.qprog[i] + amount);
        }
    }

    private static int officeLevels(Wallet w) {
        int s = 0;
        for (int v : w.office) s += v;
        return s;
    }

    private static boolean cond(Wallet w, int i) {
        return switch (i) {
            case 0 -> w.correct >= 1;
            case 1 -> w.correct >= 100;
            case 2 -> w.total >= 1000;
            case 3 -> w.total >= 10000;
            case 4 -> w.cops >= 1;
            case 5 -> w.cops >= 5;
            case 6 -> w.good >= 1;
            case 7 -> Integer.bitCount(w.calledMask) >= Data.CLIENTS.length;
            case 8 -> w.buys >= 5;
            case 9 -> officeLevels(w) >= 5;
            case 10 -> w.phoneLevel >= 4;
            case 11 -> w.helps >= 5;
            case 12 -> Data.rank(w.total) >= Data.RANKS.length - 1;
            case 13 -> w.fsb >= 1;
            case 14 -> w.traced >= 1;
            case 15 -> w.vip != 0;
            default -> false;
        };
    }

    /** Выдаёт новые награды, возвращает их тексты. */
    static List<String> checkAchievements(Wallet w) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Data.ACHS.length; i++) {
            if ((w.ach & (1 << i)) != 0 || !cond(w, i)) continue;
            w.ach |= 1 << i;
            w.money += Data.ACHS[i].reward();
            out.add("§6Награда: §e" + Data.ACHS[i].name() + " §6(+" + Data.ACHS[i].reward() + " монет)");
        }
        if (!out.isEmpty()) w.markDirty();
        return out;
    }
}
