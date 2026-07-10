package com.santeut.santeut.community.controller;

import com.santeut.santeut.community.dto.PartyEnterResponseDto;
import com.santeut.santeut.community.service.PartyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/party")
@RequiredArgsConstructor
@CrossOrigin("*") // 로컬 html에서 API 호출 시 CORS 에러 방지용(테스트용도)
public class PartyController {

    private final PartyService partyService;

    @PostMapping("{partyId}/enter")
    public ResponseEntity<PartyEnterResponseDto> enterParty(
            @PathVariable("partyId") int partyId,
            @RequestParam("userId") int userId // 테스트용이라 쿼리 파라미터로 바로 받음
    ){
        PartyEnterResponseDto response=partyService.enterParty(partyId,userId);
        return ResponseEntity.ok(response);
    }
}
