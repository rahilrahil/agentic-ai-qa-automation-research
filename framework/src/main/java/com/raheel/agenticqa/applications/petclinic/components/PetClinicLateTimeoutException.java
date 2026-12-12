package com.raheel.agenticqa.applications.petclinic.components;

import org.openqa.selenium.TimeoutException;

/**
 * A wait whose condition became true only after its time limit had passed.
 *
 * <p>The distinction matters because ChromeDriver does not return commands while a navigation is still waiting
 * for the server. A wait on a slow response therefore never sees "not there yet" at the limit; it is blocked and
 * then sees the finished page. The caller must still treat that as the timeout it is, and, unlike a response that
 * never came, the late page has replaced the state the test was in when its limit expired, so the caller restores
 * that state before reporting the failure.
 */
public final class PetClinicLateTimeoutException extends TimeoutException {
    PetClinicLateTimeoutException(String message) {
        super(message);
    }
}
