package com.barisdurak.network;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * The design rules from the README, written as tests. A rule that lives only in a document is followed until
 * the first deadline; a rule that fails the build is followed. If one of these breaks, the test says which
 * class crossed which line.
 * <p>
 * No browser needed: ArchUnit reads the compiled classes, so the whole class runs in about a second.
 */
@Tag("unit")
class ArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter().importPackages("com.barisdurak.network");
    }

    @Test
    void layersOnlyDependDownwards() {
        // tests -> flows -> pages -> actions. Nothing may reach upwards or skip a layer.
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Tests").definedBy("..tests..")
                .layer("Flows").definedBy("..flows..")
                .layer("Pages").definedBy("..pages..")
                .layer("Actions").definedBy("..actions..")
                .whereLayer("Tests").mayNotBeAccessedByAnyLayer()
                .whereLayer("Flows").mayOnlyBeAccessedByLayers("Tests")
                .whereLayer("Pages").mayOnlyBeAccessedByLayers("Flows", "Tests")
                .whereLayer("Actions").mayOnlyBeAccessedByLayers("Pages")
                .check(classes);
    }

    @Test
    void testsStateExpectationsAndNeverDriveTheBrowser() {
        noClasses().that().resideInAPackage("..tests..")
                .should().dependOnClassesThat().resideInAPackage("org.openqa.selenium..")
                .because("a test says what is expected; how the browser is driven belongs to pages and actions")
                .check(classes);
    }

    @Test
    void onlyTestsAssert() {
        noClasses().that().resideInAnyPackage("..pages..", "..flows..", "..actions..")
                .should().dependOnClassesThat().resideInAnyPackage("org.assertj..", "org.junit..")
                .because("pages and flows report state and return data; every expectation stays visible in the test")
                .check(classes);
    }

    @Test
    void onlyActionsUseSeleniumWaitApi() {
        noClasses().that().resideOutsideOfPackage("..actions..")
                .should().dependOnClassesThat().resideInAPackage("org.openqa.selenium.support.ui..")
                .because("the waiting and retry policy lives in one place: ElementActions")
                .check(classes);
    }

    @Test
    void noFixedSleeps() {
        noClasses().that().doNotHaveFullyQualifiedName("com.barisdurak.network.support.SlowMotion")
                .should().callMethod(Thread.class, "sleep", long.class)
                .because("a fixed sleep is either too short or too long; wait for a condition instead. "
                        + "The single exception is SlowMotion, the opt-in -DslowMo pacing for watching a demo")
                .check(classes);
    }

    @Test
    void noImplicitWaits() {
        noClasses()
                .should().callMethod(WebDriver.Timeouts.class, "implicitlyWait", Duration.class)
                .because("implicit waits mix with explicit waits and add up in unpredictable ways")
                .check(classes);
    }
}
