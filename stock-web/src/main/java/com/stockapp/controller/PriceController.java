package com.stockapp.controller;

import com.stockapp.model.PriceResponse;
import com.stockapp.service.PriceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 控制器：接收網頁請求，回傳 JSON。
 * 例：GET /api/prices?stock=2330&from=2026-09-01&to=2026-12-10
 */
@RestController
@RequestMapping("/api")
public class PriceController {

    private final PriceService service;

    public PriceController(PriceService service) {
        this.service = service;
    }

    @GetMapping("/prices")
    public PriceResponse prices(@RequestParam String stock,
                                @RequestParam String from,
                                @RequestParam String to) {
        return service.getPrices(stock.trim(), from, to);
    }

    /** 錯誤時回傳 {"message": "..."}，前端直接顯示 */
    @ExceptionHandler(PriceService.BadRequestException.class)
    public ResponseEntity<Map<String, String>> bad(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(PriceService.NotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
    }
}
