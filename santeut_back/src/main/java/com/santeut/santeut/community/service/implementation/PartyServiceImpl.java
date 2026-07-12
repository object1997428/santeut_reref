package com.santeut.santeut.community.service.implementation;

import com.santeut.santeut.community.common.JwtUtil;
import com.santeut.santeut.community.dto.PartyEnterResponseDto;
import com.santeut.santeut.community.entity.Party;
import com.santeut.santeut.community.entity.PartyUser;
import com.santeut.santeut.community.entity.User;
import com.santeut.santeut.community.repository.PartyRepository;
import com.santeut.santeut.community.repository.PartyUserRepository;
import com.santeut.santeut.community.repository.UserRepository;
import com.santeut.santeut.community.service.PartyService;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class PartyServiceImpl implements PartyService {

    final private PartyRepository partyRepository;
    final private UserRepository userRepository;
    final private PartyUserRepository partyUserRepository;
    final private JwtUtil jwtUtil;
    final private ObjectMapper objectMapper;


    /**
     * 해당 유저가 PartyId에 입장할 수 있는 지 검증하고 웹소켓 입장 토큰 발급
     * @param partyId
     * @param userId
     * @return
     */
    public PartyEnterResponseDto enterParty(int partyId, int userId) {
        try {
            Party party = partyRepository.findByPartyId(partyId).orElseThrow(() -> new RuntimeException("Party is not exist"));
            User user = userRepository.findByUserId(userId).orElseThrow(() -> new RuntimeException("User is not exist"));
            PartyUser partyUser = partyUserRepository.findByPartyIdAndUserId(partyId, userId).orElseThrow(() -> new RuntimeException("User is not exist in Party"));

            if (validateParty(party, userId)) {
                //파티가 B면 활성화
                if(party.getStatus()=='B') party.setPartyStatus('P');

                //토큰 발급
                return new PartyEnterResponseDto(getJwtToken(partyId, userId, user, partyUser));
            } else throw new RuntimeException("Party is not validate");
        } catch (RuntimeException e){
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    /**
     * 유저가 partyId 에서 퇴장 후, RabbitMQ 큐에서 그동안의 좌표 데이터를 받아서
     * 1. LineString 변환해서
     * 2. PartyUser의 points에 저장
     */
    @Override
    @Transactional
    public void saveTrackPoints(int partyId, int userId, LineString lineString) {
        if (lineString==null) return;

        PartyUser partyUser = partyUserRepository.findByPartyIdAndUserId(partyId, userId)
                .orElseThrow(() -> new IllegalArgumentException("해당 유저의 파티 기록이 존재하지 않습니다."));

        partyUser.addTrackPoints(lineString);
    }

    private String getJwtToken(int partyId, int userId, User user, PartyUser partyUser) {
        var claims = new HashMap<String, Object>();
        claims.put("user_id", userId);
        claims.put("user_nickname", user.getUserNickname());
        claims.put("party_id", partyId);
        claims.put("user_party_id", partyUser.getPartyUserId());
        claims.put("user_profile", user.getUserProfile());

        return jwtUtil.createToken(60000, claims); //1분
    }

    private static boolean validateParty(Party party, Integer userId) {
        //파티가 이미 진행 중
        if (party.getStatus() == 'P') {
            return true;
        }
        //파티 시작 전
        else if (party.getStatus() == 'B') {
            if (party.getUserId() == userId && party.canPartyStart()) return true;
            return false;
        }
        //파티 종료
        else return false;
    }

}
