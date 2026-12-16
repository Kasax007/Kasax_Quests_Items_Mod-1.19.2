package net.kasax.questsicons.client;

import com.google.gson.JsonParseException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.server.PackOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Puts the pack's default servers ({@link DefaultServers}) into the multiplayer list once the game has started. */
@Environment(EnvType.CLIENT)
public final class DefaultServerRunner {
    private DefaultServerRunner() {
    }

    public static void run(Minecraft mc) {
        Path file = PackOptions.file();
        if (!Files.isRegularFile(file)) return;
        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            QuestsIcons.LOGGER.warn("Could not read the default servers in {} ({})", file, e.toString());
            return;
        }
        run(mc, json, DefaultServers.journal(FabricLoader.getInstance().getConfigDir()));
    }

    /**
     * Runs the entries of {@code json} that are not in {@code journal} on the game's servers.dat.
     *
     * @return per entry that ran, what happened (for the log and the self-test)
     */
    public static Map<String, String> run(Minecraft mc, String json, Path journal) {
        Map<String, String> result = new LinkedHashMap<>();
        List<DefaultServers.Entry> all;
        try {
            all = DefaultServers.parse(json);
        } catch (JsonParseException | IllegalStateException e) {
            QuestsIcons.LOGGER.warn("Could not read the default servers ({})", e.toString());
            return result;
        }
        if (all.isEmpty()) return result;
        Set<String> done = DefaultServers.readJournal(journal);
        List<DefaultServers.Entry> todo = all.stream().filter(e -> !done.contains(e.id())).toList();
        if (todo.isEmpty()) return result;

        // A servers.dat the game cannot read stays as it is: saving the list now would replace the player's servers.
        Path dat = mc.gameDirectory.toPath().resolve("servers.dat");
        if (Files.exists(dat)) {
            try {
                NbtIo.read(dat);
            } catch (IOException | RuntimeException e) {
                QuestsIcons.LOGGER.warn("Default servers: {} cannot be read ({}); nothing is added, the game tries again at the next start", dat, e.toString());
                return result;
            }
        }
        ServerList list = new ServerList(mc);
        list.load();
        List<String> ran = new ArrayList<>();
        boolean changed = false;
        for (DefaultServers.Entry e : todo) {
            List<String> listed = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) listed.add(list.get(i).ip);
            String what;
            if (DefaultServers.plan(e, listed) == DefaultServers.Action.ALREADY_LISTED) {
                ServerData have = null;
                for (int i = 0; i < list.size() && have == null; i++) if (DefaultServers.sameAddress(list.get(i).ip, e.address())) have = list.get(i);
                what = "already listed as '" + have.name + "' (" + have.ip + "), left as it is";
            } else {
                ServerData shown = null;
                for (String spelling : DefaultServers.spellings(e.address())) {
                    shown = list.unhide(spelling);
                    if (shown != null) break;
                }
                if (shown != null) {
                    shown.name = e.name();
                    what = "shown the Direct Connect entry " + shown.ip + " as '" + e.name() + "'";
                } else {
                    list.add(new ServerData(e.name(), e.address(), ServerData.Type.OTHER), false);
                    what = "added '" + e.name() + "' (" + e.address() + ")";
                }
                // Both land at the end of the list; move the server to the top, the player's servers keep their order.
                if (e.top()) for (int i = list.size() - 1; i > 0; i--) list.swap(i, i - 1);
                what += e.top() ? " at the top of the list" : " at the bottom of the list";
                changed = true;
            }
            result.put(e.id(), what);
            ran.add(e.id());
        }
        if (changed) {
            list.save();
            // ServerList.save() only logs a failure: read the file back and keep in the journal only what is in it.
            ServerList check = new ServerList(mc);
            check.load();
            List<String> saved = new ArrayList<>();
            for (int i = 0; i < check.size(); i++) saved.add(check.get(i).ip);
            for (DefaultServers.Entry e : todo) {
                if (DefaultServers.plan(e, saved) == DefaultServers.Action.ADD) {
                    ran.remove(e.id());
                    result.put(e.id(), result.get(e.id()) + ", but servers.dat could not be saved; the game tries again at the next start");
                }
            }
        }
        for (Map.Entry<String, String> r : result.entrySet()) QuestsIcons.LOGGER.info("Default server '{}': {}", r.getKey(), r.getValue());
        if (!ran.isEmpty()) {
            try {
                DefaultServers.writeJournal(journal, ran);
            } catch (IOException ex) {
                QuestsIcons.LOGGER.warn("Could not write {} ({}); the default servers are checked again at the next start", journal, ex.toString());
            }
        }
        return result;
    }
}
