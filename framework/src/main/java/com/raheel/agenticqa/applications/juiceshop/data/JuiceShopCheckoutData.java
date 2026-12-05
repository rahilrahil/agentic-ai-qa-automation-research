package com.raheel.agenticqa.applications.juiceshop.data;

/** One generated checkout dataset. Secrets are intentionally not exposed in toString/logs. */
public record JuiceShopCheckoutData(
        String email,
        String password,
        String securityQuestion,
        String securityAnswer,
        String addressName,
        String streetAddress,
        String city,
        String state,
        String country,
        String postalCode,
        String phoneNumber
) {
    public String safeEmail() { return email; }
}
