package com.santeut.santeut.community.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HikingUserLocationsDto {
    private Integer partyId;
    private Integer userId;
    private List<String> locations;
}
