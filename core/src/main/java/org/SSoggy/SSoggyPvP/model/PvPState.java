package org.SSoggy.SSoggyPvP.model;

/** Whether a player's PvP is on right now, and what decided that. */
public record PvPState(Reason reason, boolean on) {

    /** Highest priority first. */
    public enum Reason {
        /** Just respawned after being killed by a player. */
        PROTECTED(false, "status.reason-protected"),
        /** Was in a fight moments ago. */
        COMBAT(true, "status.reason-combat"),
        SAFE_ZONE(false, "status.reason-safe-zone"),
        SAFE_WORLD(false, "status.reason-safe-world"),
        TRUCE(false, "status.reason-truce"),
        PVP_ZONE(true, "status.reason-zone"),
        PVP_WORLD(true, "status.reason-world"),
        EVENT(true, "status.reason-event"),
        DEBT(true, "status.reason-playtime"),
        /** The player's own choice. */
        TOGGLE(false, null);

        private final boolean on;
        public final String messageKey;

        Reason(boolean on, String messageKey) {
            this.on = on;
            this.messageKey = messageKey;
        }
    }

    public static PvPState forced(Reason reason) {
        return new PvPState(reason, reason.on);
    }

    public static PvPState toggle(boolean on) {
        return new PvPState(Reason.TOGGLE, on);
    }

    public boolean isForced() {
        return reason != Reason.TOGGLE;
    }
}
