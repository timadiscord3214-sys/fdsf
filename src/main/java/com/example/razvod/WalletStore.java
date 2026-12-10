package com.example.razvod;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Все кошельки сервера. Каждый игрок по умолчанию играет один, а командой
 * (команда /razvod team join) делит кошелёк с друзьями. Чужие команды не пересекаются.
 */
public class WalletStore extends PersistentState {
    final Map<String, Wallet> wallets = new HashMap<>();
    final Map<UUID, String> teams = new HashMap<>();

    static WalletStore of(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
            .getOrCreate(WalletStore::load, WalletStore::new, "razvod_store");
    }

    static WalletStore load(NbtCompound nbt) {
        WalletStore st = new WalletStore();
        NbtCompound ws = nbt.getCompound("wallets");
        for (String k : ws.getKeys()) st.wallets.put(k, Wallet.fromNbt(st, ws.getCompound(k)));
        NbtCompound ts = nbt.getCompound("teams");
        for (String k : ts.getKeys()) {
            try { st.teams.put(UUID.fromString(k), ts.getString(k)); } catch (IllegalArgumentException ignored) { }
        }
        return st;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound ws = new NbtCompound();
        wallets.forEach((k, w) -> ws.put(k, w.toNbt()));
        nbt.put("wallets", ws);
        NbtCompound ts = new NbtCompound();
        teams.forEach((id, t) -> ts.putString(id.toString(), t));
        nbt.put("teams", ts);
        return nbt;
    }

    String keyOf(UUID id) {
        String t = teams.get(id);
        return t == null ? "p:" + id : "t:" + t;
    }

    Wallet wallet(String key) { return wallets.computeIfAbsent(key, k -> new Wallet(this)); }

    Wallet of(UUID id) { return wallet(keyOf(id)); }

    String teamName(UUID id) {
        String t = teams.get(id);
        return t == null ? "" : t;
    }
}
