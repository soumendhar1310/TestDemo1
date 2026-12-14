package com.onboarding.account;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.Architectures;
import jakarta.persistence.Entity;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@AnalyzeClasses(packages = "com.onboarding.account", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule layers = Architectures.layeredArchitecture().consideringOnlyDependenciesInLayers()
      .withOptionalLayers(true)
      .layer("Controller").definedBy("..controller..")
      .layer("Service").definedBy("..service..")
      .layer("Repository").definedBy("..repository..")
      .layer("Model").definedBy("..model..")
      .layer("Seed").definedBy("..seed..")
      .layer("Security").definedBy("..security..")
      .layer("Config").definedBy("..config..")
      .layer("Web").definedBy("..web..")
      .layer("Event").definedBy("..event..")
      .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
      .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Seed", "Security", "Config", "Web", "Event")
      .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service");

  @ArchTest
  static final ArchRule controllersDoNotTouchRepositories =
      noClasses().that().resideInAPackage("..controller..").should().dependOnClassesThat()
          .resideInAPackage("..repository..");

  @ArchTest
  static final ArchRule servicesHaveNoHttpTypes =
      noClasses().that().resideInAPackage("..service..").should().dependOnClassesThat()
          .resideInAnyPackage("jakarta.servlet..", "org.springframework.http..", "org.springframework.web..");

  @ArchTest
  static final ArchRule modelDependsOnNothingAbove =
      noClasses().that().resideInAPackage("..model..").should().dependOnClassesThat()
          .resideInAnyPackage("..service..", "..controller..", "..repository..", "..dto..");

  @ArchTest
  static final ArchRule noEntityInControllerSignature =
      methods().that().areDeclaredInClassesThat().resideInAPackage("..controller..").and().arePublic()
          .should(notExposeEntities());

  @ArchTest
  static final ArchRule noRequiresNew =
      noClasses().should(new ArchCondition<JavaClass>("not use Propagation.REQUIRES_NEW") {
        @Override
        public void check(JavaClass item, ConditionEvents events) {
          boolean bad = item.getMethods().stream().anyMatch(ArchitectureTest::requiresNew)
              || item.tryGetAnnotationOfType(Transactional.class).map(t -> t.propagation() == Propagation.REQUIRES_NEW)
                  .orElse(false);
          if (bad) {
            events.add(SimpleConditionEvent.violated(item, item.getName() + " uses REQUIRES_NEW"));
          }
        }
      });

  @ArchTest
  static final ArchRule agentsCannotDecideTransitionOrOpen =
      noClasses().that().haveSimpleNameEndingWith("Agent").or().haveSimpleName("AgentService")
          .should().dependOnClassesThat().haveSimpleNameContaining("DecisionService")
          .orShould().dependOnClassesThat().haveSimpleNameContaining("LifecycleStateMachine")
          .orShould().dependOnClassesThat().haveSimpleNameContaining("OpeningService");

  @ArchTest
  static final ArchRule dtosAreRecords =
      classes().that().resideInAPackage("..dto..").should().beRecords();

  @ArchTest
  static final ArchRule noFieldInjection =
      com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields()
          .should().beAnnotatedWith(org.springframework.beans.factory.annotation.Autowired.class);

  private static boolean requiresNew(JavaMethod m) {
    return m.tryGetAnnotationOfType(Transactional.class).map(t -> t.propagation() == Propagation.REQUIRES_NEW)
        .orElse(false);
  }

  private static ArchCondition<JavaMethod> notExposeEntities() {
    return new ArchCondition<>("not expose @Entity types in parameters or return type") {
      @Override
      public void check(JavaMethod method, ConditionEvents events) {
        boolean bad = method.getRawReturnType().isAnnotatedWith(Entity.class)
            || method.getRawParameterTypes().stream().anyMatch(t -> t.isAnnotatedWith(Entity.class));
        if (bad) {
          events.add(SimpleConditionEvent.violated(method, method.getFullName() + " exposes an entity"));
        }
      }
    };
  }
}
