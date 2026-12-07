package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/** Shared encoding of values that several messages carry. */
final class NetworkCodec {

    /** Upper bound on decoded list sizes, so a bad packet cannot make the receiver allocate without limit. */
    static final int MAX_ENTRIES = 4096;

    private NetworkCodec() {
    }

    static void writeAllocation(ByteBuf buf, Allocation allocation) {
        buf.writeInt(allocation.asMap().size());
        for (Map.Entry<String, Integer> entry : allocation.asMap().entrySet()) {
            ByteBufUtils.writeUTF8String(buf, entry.getKey());
            buf.writeInt(entry.getValue());
        }
    }

    static Allocation readAllocation(ByteBuf buf) {
        int size = readSize(buf);
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < size; i++) {
            String id = ByteBufUtils.readUTF8String(buf);
            points.put(id, Math.max(0, buf.readInt()));
        }
        return Allocation.of(points);
    }

    static int readSize(ByteBuf buf) {
        int size = buf.readInt();
        if (size < 0 || size > MAX_ENTRIES) {
            throw new IllegalArgumentException("list size out of range: " + size);
        }
        return size;
    }
}
