package com.raheel.agenticqa.applications.juiceshop.data;

import com.raheel.agenticqa.config.FrameworkConfig;

import java.security.SecureRandom;
import java.util.UUID;

/** Generates independent, repeatable-in-shape (but never repeated) test identities and addresses. */
public final class JuiceShopCheckoutDataGenerator {
    private static final String ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private final SecureRandom random = new SecureRandom();

    public JuiceShopCheckoutData generate(FrameworkConfig.JuiceShopCheckoutConfig checkout) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toLowerCase();
        String addressSuffix = randomText(4);
        String postalCode = randomDigits(7);
        String phone = "03" + randomDigits(9);
        return new JuiceShopCheckoutData(
                "qa.auto." + suffix + "@example.test",
                "Qa!" + randomText(14),
                checkout.securityQuestion(),
                "Movie" + randomText(8),
                "QA Test " + addressSuffix,
                "Local test address 2, Karachi, Sindh, " + postalCode,
                "Karachi", "Sindh", "Pakistan", postalCode, phone);
    }

    private String randomText(int length) {
        StringBuilder value = new StringBuilder(length);
        for (int i = 0; i < length; i++) value.append(ALPHANUMERIC.charAt(random.nextInt(ALPHANUMERIC.length())));
        return value.toString();
    }

    private String randomDigits(int length) {
        StringBuilder value = new StringBuilder(length);
        for (int i = 0; i < length; i++) value.append(random.nextInt(10));
        return value.toString();
    }
}
