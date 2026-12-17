package org.example.facenack.global.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.h2console.autoconfigure.H2ConsoleAutoConfiguration;
import org.springframework.boot.h2console.autoconfigure.H2ConsoleProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class H2ConsoleSecurityConfigTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withUserConfiguration(H2ConsoleSecurityConfig.class);

    @ParameterizedTest
    @CsvSource({"test,true", "prod,true", "local,false", "local+prod,true", "prod+local,true"})
    void consoleChainIsNotRegisteredOutsideEnabledLocalOnlyProfile(String profiles, boolean enabled) {
        contextRunner.withInitializer(context -> context.getEnvironment().setActiveProfiles(profiles.split("\\+")))
                .withPropertyValues("spring.h2.console.enabled=" + enabled)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean("h2ConsoleSecurityFilterChain");
                });
    }

    @Test
    void consoleChainIsNotRegisteredWhenConsoleEnabledPropertyIsMissing() {
        contextRunner.withInitializer(context -> context.getEnvironment().setActiveProfiles("local"))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean("h2ConsoleSecurityFilterChain");
                });
    }

    @Test
    void productionConfigurationDoesNotActivateConsoleWithoutConnectingToDatabase() {
        contextRunner.withPropertyValues("spring.profiles.active=prod")
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(H2ConsoleAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean("h2ConsoleSecurityFilterChain");
                    assertThat(context).doesNotHaveBean(H2ConsoleProperties.class);
                    assertThat(context.getEnvironment().getProperty("spring.h2.console.enabled", Boolean.class, false))
                            .isFalse();
                });
    }
}
