package com.ferry.__package__;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

class ModularityTest{
	private static final String BASE = "com.ferry.__package__";
	private static final String DOMAIN = BASE + ".domain..";
	private static final String CORE = BASE + ".core..";
	private static final String GATEWAY = BASE + ".gateway..";
	private static final String WEB = BASE + ".web..";
	private static final JavaClasses CLASSES = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages(BASE);

	@Test
	void givenTheApplication_thenEveryClassBelongsToALayer(){
		ArchRule rule = classes().should().resideInAnyPackage(DOMAIN, CORE, GATEWAY, WEB);

		thenSoftly(softly -> softly.thenCode(() -> rule.check(CLASSES)).doesNotThrowAnyException());
	}

	@Test
	void givenTheLayers_thenDependenciesOnlyPointInward(){
		ArchRule rule = layeredArchitecture().consideringOnlyDependenciesInLayers()
				.withOptionalLayers(true)
				.layer("domain").definedBy(DOMAIN)
				.layer("core").definedBy(CORE)
				.layer("gateway").definedBy(GATEWAY)
				.layer("web").definedBy(WEB)
				.whereLayer("domain").mayOnlyBeAccessedByLayers("core", "gateway", "web")
				.whereLayer("core").mayOnlyBeAccessedByLayers("gateway", "web")
				.whereLayer("gateway").mayOnlyBeAccessedByLayers("web")
				.whereLayer("web").mayNotBeAccessedByAnyLayer();

		thenSoftly(softly -> softly.thenCode(() -> rule.check(CLASSES)).doesNotThrowAnyException());
	}

	@Test
	void givenTheDomain_thenItDependsOnlyOnTheJdk(){
		ArchRule rule = classes().that().resideInAPackage(DOMAIN)
				.should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN);

		thenSoftly(softly -> softly.thenCode(() -> rule.check(CLASSES)).doesNotThrowAnyException());
	}

	@Test
	void givenTheCore_thenItDependsOnlyOnTheJdkLombokAndTheDomain(){
		ArchRule rule = classes().that().resideInAPackage(CORE)
				.should().onlyDependOnClassesThat().resideInAnyPackage("java..", "lombok..", CORE, DOMAIN);

		thenSoftly(softly -> softly.thenCode(() -> rule.check(CLASSES)).doesNotThrowAnyException());
	}
}
