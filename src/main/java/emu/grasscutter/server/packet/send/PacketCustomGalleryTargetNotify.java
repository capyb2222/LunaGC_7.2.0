package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.CustomGalleryTargetNotifyOuterClass.CustomGalleryTargetNotify;

public class PacketCustomGalleryTargetNotify extends BasePacket {

    public PacketCustomGalleryTargetNotify(int galleryId, int targetId) {
        super(PacketOpcodes.CustomGalleryTargetNotify);

        this.setData(
                CustomGalleryTargetNotify.newBuilder()
                        .setGalleryId(galleryId)
                        .setTargetId(targetId));
    }
}
