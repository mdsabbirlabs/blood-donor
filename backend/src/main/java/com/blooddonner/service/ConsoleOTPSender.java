package com.blooddonner.service;

import org.springframework.stereotype.Component;

@Component
public class ConsoleOTPSender implements OTPSender {
    @Override public void send(String phone, String otp) {
        System.out.println("[DEMO OTP] " + phone + " -> " + otp);
    }
}
