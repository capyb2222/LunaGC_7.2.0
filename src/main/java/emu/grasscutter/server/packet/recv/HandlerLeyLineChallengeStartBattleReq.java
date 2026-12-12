package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto._ActivityAvatarInfoOuterClass._ActivityAvatarInfo;
import emu.grasscutter.net.proto._LeyLineChallengeStartBattleReqOuterClass._LeyLineChallengeStartBattleReq;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes._LeyLineChallengeStartBattleReq)
public class HandlerLeyLineChallengeStartBattleReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = _LeyLineChallengeStartBattleReq.parseFrom(payload);
        var manager = session.getPlayer().getStygianOnslaughtManager();
        if (manager == null) {
            return;
        }

        var avatarIds =
                req.getTeam().getAvatarListList().stream()
                        .map(_ActivityAvatarInfo::getAvatarId)
                        .toList();
        manager.onStartBattle(avatarIds);
    }
}
