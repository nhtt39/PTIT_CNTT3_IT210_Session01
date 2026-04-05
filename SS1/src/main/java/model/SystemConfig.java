package model;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SystemConfig {

    @Value("Chi nhánh Phùng Quang Tiến")
    private String branchName;

    @Value("08:00 AM - 10:00 PM")
    private String openingHour;

    public void displayConfig() {
        System.out.println("--- THÔNG TIN HỆ THỐNG ---");
        System.out.println("Tên chi nhánh: " + branchName);
        System.out.println("Giờ hoạt động: " + openingHour);
        System.out.println("--------------------------");
    }
}