package com.example.razvod;

import net.minecraft.network.PacketByteBuf;

/** Всё, что сервер сообщает клиенту об игре. Одинаково пишется и читается. */
public final class Snapshot {
    public static final int OPTS = 4;
    public int money, susp, total, level, calls, correct, good, cops, helps, buys, boost, ach, fsb, traced, vip;
    public int[] office = new int[5], q = new int[3], qp = new int[3], qc = new int[3];
    public int[] bought = new int[Data.SHOP.length];
    public int dialog = -1, doubt, trace;
    public String line = "", msg = "", team = "";
    public String[] opts = {"", "", "", ""};

    public void write(PacketByteBuf b) {
        b.writeInt(money); b.writeInt(susp); b.writeInt(total); b.writeInt(level);
        b.writeInt(calls); b.writeInt(correct); b.writeInt(good); b.writeInt(cops);
        b.writeInt(helps); b.writeInt(buys); b.writeInt(boost); b.writeInt(ach);
        b.writeInt(fsb); b.writeInt(traced); b.writeInt(vip);
        for (int i = 0; i < 5; i++) b.writeInt(office[i]);
        for (int i = 0; i < 3; i++) { b.writeInt(q[i]); b.writeInt(qp[i]); b.writeInt(qc[i]); }
        b.writeInt(bought.length);
        for (int v : bought) b.writeInt(v);
        b.writeInt(dialog); b.writeInt(doubt); b.writeInt(trace);
        b.writeString(line);
        for (int i = 0; i < OPTS; i++) b.writeString(opts[i]);
        b.writeString(msg);
        b.writeString(team);
    }

    public static Snapshot read(PacketByteBuf b) {
        Snapshot s = new Snapshot();
        s.money = b.readInt(); s.susp = b.readInt(); s.total = b.readInt(); s.level = b.readInt();
        s.calls = b.readInt(); s.correct = b.readInt(); s.good = b.readInt(); s.cops = b.readInt();
        s.helps = b.readInt(); s.buys = b.readInt(); s.boost = b.readInt(); s.ach = b.readInt();
        s.fsb = b.readInt(); s.traced = b.readInt(); s.vip = b.readInt();
        for (int i = 0; i < 5; i++) s.office[i] = b.readInt();
        for (int i = 0; i < 3; i++) { s.q[i] = b.readInt(); s.qp[i] = b.readInt(); s.qc[i] = b.readInt(); }
        int n = b.readInt();
        s.bought = new int[Math.max(n, 0)];
        for (int i = 0; i < n; i++) s.bought[i] = b.readInt();
        s.dialog = b.readInt(); s.doubt = b.readInt(); s.trace = b.readInt();
        s.line = b.readString();
        for (int i = 0; i < OPTS; i++) s.opts[i] = b.readString();
        s.msg = b.readString();
        s.team = b.readString();
        return s;
    }
}
