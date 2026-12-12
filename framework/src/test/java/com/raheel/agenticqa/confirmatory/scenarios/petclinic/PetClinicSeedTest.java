package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PetClinicSeedTest {
    @Test
    void lastNameSearchMatchesPrefixCaseInsensitivelyAndSorted() {
        assertThat(PetClinicSeed.namesWithLastNamePrefix("Davis")).containsExactly("Betty Davis", "Harold Davis");
        assertThat(PetClinicSeed.namesWithLastNamePrefix("davi")).containsExactly("Betty Davis", "Harold Davis");
        assertThat(PetClinicSeed.namesWithLastNamePrefix("Franklin")).containsExactly("George Franklin");
        assertThat(PetClinicSeed.namesWithLastNamePrefix("Nobody")).isEmpty();
    }

    @Test
    void seedHasTenOwnersWithUniqueIdsAndTelephones() {
        assertThat(PetClinicSeed.OWNERS).hasSize(10);
        assertThat(PetClinicSeed.OWNERS.stream().map(PetClinicSeed.Owner::id).distinct()).hasSize(10);
        assertThat(PetClinicSeed.OWNERS.stream().map(PetClinicSeed.Owner::telephone).distinct()).hasSize(10);
        assertThat(PetClinicSeed.allOwnerNames()).hasSize(10);
    }

    @Test
    void unknownOwnerIsRejected() {
        assertThatThrownBy(() -> PetClinicSeed.owner(99)).isInstanceOf(IllegalArgumentException.class);
    }
}
