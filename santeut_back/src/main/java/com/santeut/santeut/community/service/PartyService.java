package com.santeut.santeut.community.service;

import com.santeut.santeut.community.dto.PartyEnterResponseDto;

public interface PartyService {
    public PartyEnterResponseDto enterParty(int partyId, int userId);
}
