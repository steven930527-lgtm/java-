package com.stockapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 程式進入點：執行後打開 http://localhost:8080 */
@SpringBootApplication
public class StockWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockWebApplication.class, args);
    }
}
