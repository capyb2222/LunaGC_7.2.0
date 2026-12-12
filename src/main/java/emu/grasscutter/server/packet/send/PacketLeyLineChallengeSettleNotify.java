package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto._LeyLineChallengeSettleNotifyOuterClass._LeyLineChallengeSettleNotify;

public class PacketLeyLineChallengeSettleNotify extends BasePacket {

    public PacketLeyLineChallengeSettleNotify(
            int difficulty, int round, boolean succeeded, boolean newRecord) {
        super(PacketOpcodes._LeyLineChallengeSettleNotify);

        this.setData(
                _LeyLineChallengeSettleNotify.newBuilder()
                        .setDifficulty(difficulty)
                        .setCurRoundNum(round)
                        .setIsSucc(succeeded)
                        .setIsNewRecord(newRecord));
    }
}
