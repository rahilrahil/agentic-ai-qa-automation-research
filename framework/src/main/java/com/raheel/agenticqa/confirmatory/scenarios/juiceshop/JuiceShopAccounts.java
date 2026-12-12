package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.confirmatory.IndependentChannel;
import java.security.SecureRandom;
import java.util.Objects;

/**
 * Test accounts of the Juice Shop scenarios. Credentials are generated once per JVM and live only in memory:
 * they are never written to source, logs or evidence, and they differ on every study run. Juice Shop reseeds
 * its database on every restart, which deletes registered users, so every use first calls {@link #ensureExists}.
 */
final class JuiceShopAccounts {
    /** Longer than the 16 characters that the password-length regression rejects, so it is affected by it. */
    private static final int LONG_PASSWORD_LENGTH = 24;
    /** At most 16 characters, so a regression keyed on password length does not apply to it. */
    private static final int SHORT_PASSWORD_LENGTH = 12;
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    record Account(String email, String password) {
        @Override
        public String toString() {
            return "Account[" + email + "]";
        }
    }

    private static final Account PRIMARY = generate("study", LONG_PASSWORD_LENGTH);
    private static final Account SECONDARY = generate("other", SHORT_PASSWORD_LENGTH);

    private JuiceShopAccounts() { }

    /** The account the tests sign in as; its password is longer than 16 characters. */
    static Account primary() {
        return PRIMARY;
    }

    /** A second, unrelated account whose password is at most 16 characters. */
    static Account secondary() {
        return SECONDARY;
    }

    /** A new, never used account with a password of at most 16 characters. */
    static Account fresh() {
        return generate("new", SHORT_PASSWORD_LENGTH);
    }

    static Account generate(String prefix, int passwordLength) {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < passwordLength; i++) password.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return new Account(prefix + "-" + Long.toHexString(RANDOM.nextLong() & 0xffffffffffL) + "@example.test", password.toString());
    }

    /** Registers the account through the application's own API; an already registered account is left unchanged. */
    static void ensureExists(IndependentChannel channel, String directBaseUrl, Account account) {
        Objects.requireNonNull(account, "account is required");
        String body = "{\"email\":\"" + account.email() + "\",\"password\":\"" + account.password()
                + "\",\"passwordRepeat\":\"" + account.password() + "\"}";
        IndependentChannel.Response response = channel.postJson(JuiceShopSeed.url(directBaseUrl, "api/Users"), body);
        if (response.status() == -1) throw new IllegalStateException("application is not reachable to register the test account");
    }
}
