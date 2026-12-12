package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PetClinicHtmlTest {
    private static final String RESULTS = """
            <table id="owners" class="table table-striped"><thead><tr><th>Name</th></tr></thead>
            <tr><td><a href="/owners/2" >Betty Davis</a></a></td><td>638 Cardinal Ave.</td></tr>
            <tr><td><a href="/owners/4" >Harold Davis</a></a></td><td>563 Friendly St.</td></tr>
            </table>""";
    private static final String DETAIL = """
            <table class="table table-striped"><tr><th>Name</th>
            <td><b>Jean Coleman</b></td></tr><tr><th>Telephone</th><td>6085552654</td></tr></table>
            <table class="table table-striped"><tr><td valign="top"><dl class="dl-horizontal"><dt>Name</dt>
            <dd>Max</dd><dt>Type</dt><dd>cat</dd></dl></td><td valign="top"><table class="table-condensed">
            <tr><td>2013-01-02</td><td>rabies shot</td></tr><tr><td>2013-01-03</td><td>neutered</td></tr>
            <tr><td><a href="6/pets/8/edit">Edit Pet</a></td><td><a href="6/pets/8/visits/new">Add Visit</a></td></tr>
            </table></td></tr>
            <tr><td valign="top"><dl class="dl-horizontal"><dt>Name</dt><dd>Samantha</dd></dl></td>
            <td><table class="table-condensed"><tr><td>2013-01-01</td><td>rabies shot</td></tr></table></td></tr></table>""";

    @Test
    void readsOwnerRowsFromResultsTableAndIgnoresOtherTables() {
        assertThat(PetClinicHtml.ownerRows(RESULTS)).containsExactly("Betty Davis", "Harold Davis");
        assertThat(PetClinicHtml.ownerRows(DETAIL)).isEmpty();
    }

    @Test
    void ownersShownCoversResultListAndSingleOwnerPage() {
        assertThat(PetClinicHtml.ownersShown(RESULTS)).containsExactly("Betty Davis", "Harold Davis");
        assertThat(PetClinicHtml.ownersShown(DETAIL)).containsExactly("Jean Coleman");
    }

    @Test
    void readsOwnerRecordFields() {
        assertThat(PetClinicHtml.detailName(DETAIL)).contains("Jean Coleman");
        assertThat(PetClinicHtml.detailTelephone(DETAIL)).contains("6085552654");
        assertThat(PetClinicHtml.detailName(RESULTS)).isEmpty();
    }

    @Test
    void readsVisitsPerPetWithoutMixingNeighbouringPets() {
        assertThat(PetClinicHtml.petNames(DETAIL)).containsExactly("Max", "Samantha");
        assertThat(PetClinicHtml.petVisits(DETAIL).get("Max")).containsExactly("rabies shot", "neutered");
        assertThat(PetClinicHtml.petVisits(DETAIL).get("Samantha")).containsExactly("rabies shot");
    }

    @Test
    void readsVetNames() {
        String vets = "<table id=\"vets\"><tr><td>James Carter</td><td><span>none</span></td></tr>"
                + "<tr><td>Helen Leary</td><td>radiology</td></tr></table>";
        assertThat(PetClinicHtml.vetRows(vets)).containsExactly("James Carter", "Helen Leary");
    }

    @Test
    void pathStripsOriginQueryAndSessionSuffix() {
        assertThat(PetClinicHtml.pathOf("http://localhost:8090/owners/11;jsessionid=ABC123?x=1")).isEqualTo("/owners/11");
        assertThat(PetClinicHtml.pathOf("http://127.0.0.1:8190/")).isEqualTo("/");
    }

    @Test
    void emptyPageYieldsNoFacts() {
        assertThat(PetClinicHtml.ownerRows("")).isEqualTo(List.of());
        assertThat(PetClinicHtml.petVisits("<html></html>")).isEmpty();
    }
}
