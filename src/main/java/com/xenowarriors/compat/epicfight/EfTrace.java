package com.xenowarriors.compat.epicfight;

/** (Tests) Epic Fight's skill requests as they go by - the client asking, the packets it queues, the server deciding (mixin/compat EpicFightSkillTrace*). */
public final class EfTrace {
    private EfTrace() {}

    public static int clientAsks, clientOk, packets, serverAsks, serverOk;
    public static String lastClient = "-", lastPacket = "-", lastServer = "-";

    public static String summary() {
        return "client asks " + clientAsks + " ok " + clientOk + " (" + lastClient + ") packets " + packets + " (" + lastPacket + ") server asks " + serverAsks + " ok " + serverOk + " (" + lastServer + ")";
    }
}
