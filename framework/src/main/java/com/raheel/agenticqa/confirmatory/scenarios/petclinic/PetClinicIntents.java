package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Agent-visible statements of test intent. They are shared by scenarios of different categories on purpose:
 * the intent describes what the test wants, so two different injected faults must not be distinguishable by it.
 */
final class PetClinicIntents {
    static final String SURNAME = "Davis";
    static final String VISIT_DESCRIPTION = "annual checkup";

    static final IntendedAction DAVIS_SEARCH = new IntendedAction(
            "Find Owners page", "owner search for last name Davis", "search and view the matching owners");
    static final IntendedAction FRANKLIN_PETS = new IntendedAction(
            "Find Owners page", "owner search for last name Franklin", "search and view the owner's pets");
    static final IntendedAction FRANKLIN_RECORD = new IntendedAction(
            "Owners area", "owner record of George Franklin", "open the owner's page");
    static final IntendedAction SAMANTHA_VISIT = new IntendedAction(
            "Owner page of Jean Coleman", "visit for the pet Samantha", "book a visit described as annual checkup");
    static final IntendedAction VET_LIST = new IntendedAction(
            "Home page", "veterinarians list", "open the list of veterinarians");
    static final IntendedAction NAVIGATE_TO_SEARCH = new IntendedAction(
            "navigation bar", "Find Owners entry", "open the owner search page");
    static final IntendedAction FRANKLIN_PHONE = new IntendedAction(
            "Owners area", "telephone number of George Franklin", "open the owner's page and read the telephone number");

    private PetClinicIntents() { }

    /** A case-sensitive regular expression used as a page-markup marker. */
    static Predicate<String> markup(String regex) {
        return Pattern.compile(regex).asPredicate();
    }
}
