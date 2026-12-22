package com.wudaifinance;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/** 守住两条规则：模块之间只通过 api 包往来；模块内部按 MVC 分层，只能自上而下调用。 */
class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages("com.wudaifinance");

    @Test
    void modulesOnlyUseEachOthersApi() {
        ApplicationModules.of(WudaiFinanceApplication.class).verify();
    }

    @Test
    void layersOnlyCallDownwards() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Controller").definedBy("com.wudaifinance.*.controller..")
                .layer("Service").definedBy("com.wudaifinance.*.service..")
                .layer("Repository").definedBy("com.wudaifinance.*.repository..")
                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .check(CLASSES);
    }

    @Test
    void controllersAndApiDoNotExposeEntities() {
        noClasses().that().resideInAnyPackage("com.wudaifinance.*.controller..", "com.wudaifinance.*.api..")
                .should().dependOnClassesThat().resideInAPackage("com.wudaifinance.*.entity..").check(CLASSES);
    }
}
