package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GalleryInitNotifyOuterClass.GalleryInitNotify;

public class PacketGalleryInitNotify extends BasePacket {

    public PacketGalleryInitNotify(int galleryId) {
        super(PacketOpcodes._GalleryInitNotify);

        this.setData(GalleryInitNotify.newBuilder().setGalleryId(galleryId));
    }
}
