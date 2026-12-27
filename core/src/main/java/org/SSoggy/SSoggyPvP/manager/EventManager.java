package org.SSoggy.SSoggyPvP.manager;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.BarColor;
import org.SSoggy.SSoggyPvP.model.BarStyle;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;
import org.SSoggy.SSoggyPvP.util.Text;

/** Server-wide PvP events and truces, started with {@code /pvpadmin event}. A restart ends them. */
public final class EventManager {

    public enum Mode { NONE, PVP, TRUCE }

    private final PvPCore core;
    private Mode mode = Mode.NONE;
    private long totalSeconds; // 0 = until stopped
    private long secondsLeft;

    public EventManager(PvPCore core) {
        this.core = core;
    }

    public Mode mode() {
        return mode;
    }

    /** Starts an event. {@code seconds} of 0 means until it is stopped. */
    public void start(Mode newMode, long seconds) {
        mode = newMode;
        totalSeconds = seconds;
        secondsLeft = seconds;
        String key = newMode == Mode.PVP ? "event-start" : "truce-start";
        String time = seconds == 0 ? core.config().text("status.until-stopped")
                : core.config().text("status.for-time", "%time%", Text.time(seconds));
        core.broadcast(key, "%time%", time);
        for (PvPPlayer player : core.platform().onlinePlayers()) {
            core.title(player, key, "%time%", time);
            core.sound(player, "event");
            showBar(player);
        }
    }

    /** Ends the event and tells everyone. Returns false when there is none. */
    public boolean stop() {
        if (mode == Mode.NONE) return false;
        core.broadcast(mode == Mode.PVP ? "event-end" : "truce-end");
        mode = Mode.NONE;
        for (PvPPlayer player : core.platform().onlinePlayers()) {
            core.sound(player, "event");
            player.hideBar(PvPPlayer.Bar.EVENT);
        }
        return true;
    }

    public void onJoin(PvPPlayer player) {
        if (mode != Mode.NONE) showBar(player);
    }

    public void tick() {
        if (mode == Mode.NONE) return;
        if (totalSeconds > 0 && --secondsLeft <= 0) {
            stop();
            return;
        }
        core.platform().onlinePlayers().forEach(this::showBar);
    }

    private void showBar(PvPPlayer player) {
        if (!core.config().getBoolean("event-bossbar.enabled")) {
            player.hideBar(PvPPlayer.Bar.EVENT);
            return;
        }
        String title = core.config().text(mode == Mode.PVP ? "event-bossbar.title" : "event-bossbar.truce-title",
                "%time%", totalSeconds == 0 ? "" : Text.time(secondsLeft));
        // without an end time, the space and color in front of it have no use either
        title = title.replaceFirst("(\\s|§.)+$", "");
        player.showBar(PvPPlayer.Bar.EVENT, title, mode == Mode.PVP ? BarColor.PURPLE : BarColor.GREEN, BarStyle.SOLID,
                totalSeconds == 0 ? 1 : (float) secondsLeft / totalSeconds);
    }
}
