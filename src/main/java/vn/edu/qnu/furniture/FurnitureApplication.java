package vn.edu.qnu.furniture;

import org.salespointframework.EnableSalespoint;
import org.springframework.boot.SpringApplication;

/**
 * Diem khoi chay ung dung Quan ly cua hang do noi that nho (Nhom 3 - De tai 22).
 * Su dung @EnableSalespoint de kich hoat Spring Boot va Salespoint Framework 10.1.0.
 */
@EnableSalespoint
public class FurnitureApplication {

    public static void main(String[] args) {
        SpringApplication.run(FurnitureApplication.class, args);
    }
}
