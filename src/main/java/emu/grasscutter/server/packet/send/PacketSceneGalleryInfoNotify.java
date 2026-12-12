package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneGalleryInfoOuterClass.SceneGalleryInfo;
import emu.grasscutter.net.proto.SceneGalleryInfoNotifyOuterClass.SceneGalleryInfoNotify;

public class PacketSceneGalleryInfoNotify extends BasePacket {

    public PacketSceneGalleryInfoNotify(SceneGalleryInfo galleryInfo) {
        super(PacketOpcodes.SceneGalleryInfoNotify);

        this.setData(SceneGalleryInfoNotify.newBuilder().setGalleryInfo(galleryInfo));
    }
}
