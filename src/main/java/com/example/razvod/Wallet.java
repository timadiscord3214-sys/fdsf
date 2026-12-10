package com.example.razvod;

import net.minecraft.nbt.NbtCompound;

import java.util.Random;

/** Данные одной команды (или одиночного игрока). */
public class Wallet {
    final WalletStore store;
    int money, suspicion, total, phoneLevel;
    int calls, correct, good, cops, helps, buys, fsb, traced;
    int ach, calledMask, vip;
    int boost;                       // оставшиеся тики удвоенных выплат
    double frac;                     // дробная часть дохода офиса
    int eventTimer;                  // тиков до следующего события
    int[] office = new int[5];
    long questDay = -1;
    int[] quests = {0, 3, 6};
    int[] qprog = new int[3];
    int[] qclaim = new int[3];
    int[] bought = new int[64];

    Wallet(WalletStore store) {
        this.store = store;
        this.eventTimer = 6000 + new Random().nextInt(6000);
    }

    void markDirty() { store.markDirty(); }

    private static void fill(int[] dst, int[] src) {
        for (int i = 0; i < dst.length && i < src.length; i++) dst[i] = src[i];
    }

    static Wallet fromNbt(WalletStore store, NbtCompound n) {
        Wallet w = new Wallet(store);
        w.money = n.getInt("money");
        w.suspicion = n.getInt("suspicion");
        w.total = n.getInt("total");
        w.phoneLevel = n.getInt("phoneLevel");
        w.calls = n.getInt("calls");
        w.correct = n.getInt("correct");
        w.good = n.getInt("good");
        w.cops = n.getInt("cops");
        w.helps = n.getInt("helps");
        w.buys = n.getInt("buys");
        w.fsb = n.getInt("fsb");
        w.traced = n.getInt("traced");
        w.ach = n.getInt("ach");
        w.vip = n.getInt("vip");
        w.calledMask = n.getInt("calledMask");
        w.boost = n.getInt("boost");
        w.frac = n.getDouble("frac");
        w.questDay = n.contains("questDay") ? n.getLong("questDay") : -1;
        fill(w.office, n.getIntArray("office"));
        fill(w.quests, n.getIntArray("quests"));
        fill(w.qprog, n.getIntArray("qprog"));
        fill(w.qclaim, n.getIntArray("qclaim"));
        fill(w.bought, n.getIntArray("bought"));
        return w;
    }

    NbtCompound toNbt() {
        NbtCompound n = new NbtCompound();
        n.putInt("money", money);
        n.putInt("suspicion", suspicion);
        n.putInt("total", total);
        n.putInt("phoneLevel", phoneLevel);
        n.putInt("calls", calls);
        n.putInt("correct", correct);
        n.putInt("good", good);
        n.putInt("cops", cops);
        n.putInt("helps", helps);
        n.putInt("buys", buys);
        n.putInt("fsb", fsb);
        n.putInt("traced", traced);
        n.putInt("ach", ach);
        n.putInt("vip", vip);
        n.putInt("calledMask", calledMask);
        n.putInt("boost", boost);
        n.putDouble("frac", frac);
        n.putLong("questDay", questDay);
        n.putIntArray("office", office);
        n.putIntArray("quests", quests);
        n.putIntArray("qprog", qprog);
        n.putIntArray("qclaim", qclaim);
        n.putIntArray("bought", bought);
        return n;
    }
}
