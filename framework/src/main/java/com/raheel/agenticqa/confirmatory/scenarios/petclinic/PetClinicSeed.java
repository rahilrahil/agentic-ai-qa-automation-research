package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import java.util.List;
import java.util.Locale;

/**
 * The seeded PetClinic data the oracles compare against. The values come from the application's own
 * {@code db/h2/data.sql} (the H2 database is reseeded on every start) and were read back from the running
 * application. They are constants on purpose: an oracle that derived its expectation from the page under
 * test could be satisfied by the very fault it is meant to detect. {@link PetClinicChecks#baseline} proves
 * the constants still match the running application before every fault group.
 */
final class PetClinicSeed {
    private PetClinicSeed() { }

    record Owner(int id, String firstName, String lastName, String address, String telephone, List<String> petNames) {
        String fullName() {
            return firstName + " " + lastName;
        }
    }

    static final List<Owner> OWNERS = List.of(
            new Owner(1, "George", "Franklin", "110 W. Liberty St.", "6085551023", List.of("Leo")),
            new Owner(2, "Betty", "Davis", "638 Cardinal Ave.", "6085551749", List.of("Basil")),
            new Owner(3, "Eduardo", "Rodriquez", "2693 Commerce St.", "6085558763", List.of("Jewel", "Rosy")),
            new Owner(4, "Harold", "Davis", "563 Friendly St.", "6085553198", List.of("Iggy")),
            new Owner(5, "Peter", "McTavish", "2387 S. Fair Way", "6085552765", List.of("George")),
            new Owner(6, "Jean", "Coleman", "105 N. Lake St.", "6085552654", List.of("Max", "Samantha")),
            new Owner(7, "Jeff", "Black", "1450 Oak Blvd.", "6085555387", List.of("Lucky")),
            new Owner(8, "Maria", "Escobito", "345 Maple St.", "6085557683", List.of("Mulligan")),
            new Owner(9, "David", "Schroeder", "2749 Blackhawk Trail", "6085559435", List.of("Freddy")),
            new Owner(10, "Carlos", "Estaban", "2335 Independence La.", "6085555487", List.of("Lucky", "Sly")));

    /** Seeded visit descriptions per pet of owner 6, in display order. */
    static final List<String> MAX_VISITS = List.of("rabies shot", "neutered");
    static final List<String> SAMANTHA_VISITS = List.of("rabies shot", "spayed");

    /** Names on the first page of the veterinarians list. */
    static final List<String> FIRST_PAGE_VETS =
            List.of("James Carter", "Helen Leary", "Linda Douglas", "Rafael Ortega", "Henry Stevens");

    static Owner owner(int id) {
        return OWNERS.stream().filter(owner -> owner.id() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No seeded owner " + id));
    }

    /** PetClinic matches last names by case-insensitive prefix. */
    static List<String> namesWithLastNamePrefix(String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return OWNERS.stream().filter(owner -> owner.lastName().toLowerCase(Locale.ROOT).startsWith(lower))
                .map(Owner::fullName).sorted().toList();
    }

    static List<String> allOwnerNames() {
        return namesWithLastNamePrefix("");
    }
}
