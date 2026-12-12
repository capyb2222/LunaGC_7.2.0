package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.leyline.LeyLineChallengeConfig;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PPOCEOJDNALOuterClass.PPOCEOJDNAL;
import emu.grasscutter.net.proto._GalleryContextEntryOuterClass._GalleryContextEntry;
import emu.grasscutter.net.proto._GalleryContextUpdateNotifyOuterClass._GalleryContextUpdateNotify;

public class PacketGalleryContextUpdateNotify extends BasePacket {

    public PacketGalleryContextUpdateNotify(LeyLineChallengeConfig.Context context) {
        super(PacketOpcodes._GalleryContextUpdateNotify);

        var entry = _GalleryContextEntry.newBuilder();
        if (context.getValues() != null) {
            entry.putAllPMLGCECIDLH(context.getValues());
        }

        this.setData(
                _GalleryContextUpdateNotify.newBuilder()
                        .setData(
                                PPOCEOJDNAL.newBuilder()
                                        .setTitle(context.getTitle())
                                        .addBDKFOMLHGAJ(entry)));
    }
}
