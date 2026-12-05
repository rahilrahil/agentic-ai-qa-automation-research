package com.raheel.agenticqa.applications.orangehrm.workflows;

import com.raheel.agenticqa.applications.orangehrm.components.MainNavigationComponent;
import com.raheel.agenticqa.applications.orangehrm.pages.AddEmployeePage;
import com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage;
import com.raheel.agenticqa.applications.orangehrm.pages.EmployeePersonalDetailsPage;
import com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage;
import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.WebDriver;

import java.security.SecureRandom;

/** One generated employee per scenario; navigation and form interactions are reusable. */
public final class OrangeHrmEmployeeCreationWorkflow {
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final SecureRandom random = new SecureRandom();
    private WebDriver driver;
    private FrameworkConfig config;
    private String firstName;
    private String lastName;
    private String employeeId;

    public void login(WebDriver driver, FrameworkConfig config) {
        this.driver = driver;
        this.config = config;
        var app = config.applications().orangeHrm();
        new OrangeHrmLoginPage(driver, timeout()).open(app.baseUrl())
                .loginAs(app.username(), app.password());
        new MainNavigationComponent(driver, timeout()).isVisible();
    }

    public void openForm() {
        new MainNavigationComponent(driver, timeout()).openEmployeeList();
        EmployeeListPage list = new EmployeeListPage(driver, timeout());
        // The baseline navigation gate is the page container.  The employee table
        // is intentionally reserved for locator-drift detection because a clean
        // or freshly reset database may render no rows while the page is usable.
        if (!list.pageIsReady()) throw new IllegalStateException("Employee list page did not open");
        list.openAddEmployeeForm();
        if (!page().isReady()) throw new IllegalStateException("Add Employee form did not open");
    }

    public boolean formReady() { return page().isReady(); }

    public void enterGeneratedName() {
        firstName = "QA" + suffix(6);
        lastName = "Test" + suffix(6);
        employeeId = "QA" + suffix(8);
        page().enterEmployee(firstName, lastName, employeeId);
    }

    public void submit() { page().submit(); }

    public boolean personalDetailsOpened() {
        return new EmployeePersonalDetailsPage(driver, timeout()).containsEmployee(firstName, lastName);
    }

    public String generatedName() { return firstName + " " + lastName; }

    private String suffix(int length) {
        StringBuilder result = new StringBuilder(length);
        for (int i = 0; i < length; i++) result.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        return result.toString();
    }

    private AddEmployeePage page() { return new AddEmployeePage(driver, timeout()); }
    private int timeout() { return config.runtime().standardTimeoutSeconds(); }
}
