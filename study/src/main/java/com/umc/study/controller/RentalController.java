package com.umc.study.controller;

import com.umc.study.service.RentalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(name = "대여 (4주차 실습)", description = "JPA 연습용 도서 대여 API. 영화 서비스와 무관합니다.")
@RequestMapping("/rentals")
@RequiredArgsConstructor
public class RentalController {

    private final RentalService rentalService;

    @PostMapping
    public String createRental(@RequestBody Map<String, Object> body) {

        rentalService.createRental(body);

        return "도서 대여가 완료되었습니다!";
    }
}