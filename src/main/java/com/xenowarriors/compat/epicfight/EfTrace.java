package com.xenowarriors.compat.epicfight;

/** (Tests) Epic Fight's skill requests as they go by - the client asking, the packets it queues, the server deciding (mixin/compat EpicFightSkillTrace*). */
public final class EfTrace {
    private EfTrace() {}

    public static int clientAsks, clientOk, packets, arrivals, serverAsks, serverOk;
    public static String lastClient = "-", lastPacket = "-", lastArrival = "-", lastServer = "-";

    /** A skill request reached the server (its slot and kind, read off its fields). */
    public static void arrived(Object m) {
        arrivals++;
        StringBuilder b = new StringBuilder();
        try {
            for (var f : m.getClass().getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType() == net.minecraft.network.FriendlyByteBuf.class) continue;
                f.setAccessible(true);
                b.append(f.getName()).append('=').append(f.get(m)).append(' ');
            }
        } catch (Throwable t) { b.append(t); }
        lastArrival = b.toString().trim();
    }

    public static String summary() {
        return "client asks " + clientAsks + " ok " + clientOk + " (" + lastClient + ") packets " + packets + " (" + lastPacket + ") arrived " + arrivals + " (" + lastArrival + ") server asks " + serverAsks + " ok " + serverOk + " (" + lastServer + ")";
    }
}
