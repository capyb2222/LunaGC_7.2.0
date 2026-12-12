package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GalleryStartNotifyOuterClass.GalleryStartNotify;

public class PacketGalleryStartNotify extends BasePacket {

    public PacketGalleryStartNotify(int galleryId, int ownerUid, int startTime, int endTime) {
        super(PacketOpcodes.GalleryStartNotify);

        this.setData(
                GalleryStartNotify.newBuilder()
                        .setGalleryId(galleryId)
                        .setOwnerUid(ownerUid)
                        .setStartTime(startTime)
                        .setEndTime(endTime));
    }
}
