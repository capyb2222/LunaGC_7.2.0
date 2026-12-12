package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneGalleryInfoOuterClass.SceneGalleryInfo;
import emu.grasscutter.net.proto._LeyLineChallengeInfoNotifyOuterClass._LeyLineChallengeInfoNotify;
import emu.grasscutter.net.proto._LeyLineChallengeStageOuterClass._LeyLineChallengeStage;

public class PacketLeyLineChallengeInfoNotify extends BasePacket {

    public PacketLeyLineChallengeInfoNotify(
            int ownerUid,
            int difficulty,
            int round,
            _LeyLineChallengeStage stage,
            long stageBeginTime,
            SceneGalleryInfo galleryInfo) {
        super(PacketOpcodes._LeyLineChallengeInfoNotify);

        var proto =
                _LeyLineChallengeInfoNotify.newBuilder()
                        .setOwnerUid(ownerUid)
                        .setDifficulty(difficulty)
                        .setCurRoundNum(round)
                        .setStage(stage)
                        .setStageBeginTime(stageBeginTime);
        if (galleryInfo != null) {
            proto.setGalleryInfo(galleryInfo);
        }

        this.setData(proto);
    }
}
