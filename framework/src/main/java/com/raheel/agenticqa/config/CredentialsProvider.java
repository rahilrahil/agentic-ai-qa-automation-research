package com.raheel.agenticqa.config;

/** Creates the local research-account credentials explicitly stored in the framework configuration. */
public final class CredentialsProvider {
    public Credentials load(FrameworkConfig.ApplicationConfig application) {
        return new Credentials(application.username(), application.password());
    }
}
