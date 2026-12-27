package org.SSoggy.SSoggyPvP.platform;

/** Whoever runs a command: a player, the console, a command block. */
public interface CommandSource {

    String name();

    boolean hasPermission(String permission);

    /** Sends one chat line. The text already uses § color codes. */
    void send(String text);
}
