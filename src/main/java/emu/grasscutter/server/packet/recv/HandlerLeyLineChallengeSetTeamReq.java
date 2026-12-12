package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto._ActivityAvatarInfoOuterClass._ActivityAvatarInfo;
import emu.grasscutter.net.proto._LeyLineChallengeSetTeamReqOuterClass._LeyLineChallengeSetTeamReq;
import emu.grasscutter.server.game.GameSession;
import java.util.ArrayList;

@Opcodes(PacketOpcodes._LeyLineChallengeSetTeamReq)
public class HandlerLeyLineChallengeSetTeamReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = _LeyLineChallengeSetTeamReq.parseFrom(payload);
        var manager = session.getPlayer().getStygianOnslaughtManager();
        if (manager == null) {
            return;
        }

        var avatarIds = new ArrayList<Integer>();
        req.getTeamListList()
                .forEach(
                        team ->
                                team.getAvatarListList().stream()
                                        .map(_ActivityAvatarInfo::getAvatarId)
                                        .forEach(avatarIds::add));

        manager.onSetTeam(req.getDifficulty(), avatarIds);
    }
}
