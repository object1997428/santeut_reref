package com.santeut.santeut.community.service;

import com.santeut.santeut.community.dto.PartyEnterResponseDto;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineString;

public interface PartyService {
    public PartyEnterResponseDto enterParty(int partyId, int userId);

    public void saveTrackPoints(int partyId, int userId, LineString lineString);
}
