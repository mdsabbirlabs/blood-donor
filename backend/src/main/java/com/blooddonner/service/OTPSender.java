package com.blooddonner.service;

/** POLYMORPHISM: ConsoleOTPSender now (demo), SmsOTPSender (SSL Wireless / Twilio) later. */
public interface OTPSender { void send(String phone, String otp); }
