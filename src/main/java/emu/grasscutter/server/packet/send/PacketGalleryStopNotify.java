package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GalleryStopNotifyOuterClass.GalleryStopNotify;
import emu.grasscutter.net.proto.GalleryStopReasonOuterClass.GalleryStopReason;

public class PacketGalleryStopNotify extends BasePacket {

    public PacketGalleryStopNotify(int galleryId, GalleryStopReason reason) {
        super(PacketOpcodes.GalleryStopNotify);

        this.setData(
                GalleryStopNotify.newBuilder().setGalleryId(galleryId).setReason(reason));
    }
}
