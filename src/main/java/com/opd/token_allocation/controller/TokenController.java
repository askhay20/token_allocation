package com.opd.token_allocation.controller;

import com.opd.token_allocation.dto.TokenRequestDto;
import com.opd.token_allocation.service.TokenAllocationService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tokens")
public class TokenController {

    private final TokenAllocationService tokenService;

    public TokenController(TokenAllocationService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping("/book")
    public Object bookToken(@RequestBody TokenRequestDto request) {
        return tokenService.bookToken(request);
    }

    @PostMapping("/cancel/{tokenId}")
    public void cancel(@PathVariable Long tokenId) {
        tokenService.cancelToken(tokenId);
    }

    @PostMapping("/delay/{tokenId}")
    public void markDelayed(@PathVariable Long tokenId) {
        tokenService.markPatientDelayed(tokenId);
    }
}
