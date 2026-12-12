package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetAllSceneGalleryInfoRspOuterClass.GetAllSceneGalleryInfoRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;

public class PacketGetAllSceneGalleryInfoRsp extends BasePacket {

    public PacketGetAllSceneGalleryInfoRsp(Player player) {
        super(PacketOpcodes.GetAllSceneGalleryInfoRsp);

        var proto = GetAllSceneGalleryInfoRsp.newBuilder().setRetcode(Retcode.RET_SUCC_VALUE);

        var stygian = player.getStygianOnslaughtManager();
        if (stygian != null) {
            proto.addAllGalleryInfoList(stygian.getActiveGalleryInfos());
        }

        this.setData(proto);
    }
}
