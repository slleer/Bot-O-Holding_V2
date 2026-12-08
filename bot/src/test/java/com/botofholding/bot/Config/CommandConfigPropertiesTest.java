package com.botofholding.bot.Config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.handler.NoUnboundElementsBindHandler;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class CommandConfigPropertiesTest {

    private static final String PREFIX = "bot.commands";
    private static final String DEFAULTS_FILE = "command-defaults.properties";

    @Test
    void commandDefaultsBindCleanlyAndPopulateEveryField() throws Exception {
        Properties defaults = PropertiesLoaderUtils.loadProperties(new ClassPathResource(DEFAULTS_FILE));

        CommandConfig config = bindStrictly(new MapConfigurationPropertySource(defaults));

        assertAllFieldsPopulated(config, DEFAULTS_FILE);
        assertThat(config.getTheme()).isEqualTo("generic");
        assertThat(config.getDiscordChoiceLimit()).isEqualTo(25);
    }

    @Test
    void allThemePropertiesFilesBindStrictlyWithDefaults() throws Exception {
        Properties defaults = PropertiesLoaderUtils.loadProperties(new ClassPathResource(DEFAULTS_FILE));
        Resource[] profileResources = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:application-*.properties");

        List<String> validatedThemes = new ArrayList<>();
        for (Resource resource : profileResources) {
            Properties profileProps = PropertiesLoaderUtils.loadProperties(resource);
            boolean hasCommandOverrides = profileProps.stringPropertyNames().stream()
                    .anyMatch(key -> key.startsWith(PREFIX + "."));
            if (!hasCommandOverrides) {
                continue;
            }

            // Profile properties layered ahead of defaults, mirroring Spring Boot precedence
            CommandConfig config = bindStrictly(
                    new MapConfigurationPropertySource(profileProps),
                    new MapConfigurationPropertySource(defaults)
            );

            String filename = resource.getFilename();
            assertAllFieldsPopulated(config, filename);
            validatedThemes.add(filename);
        }

        assertThat(validatedThemes)
                .as("Expected at least application-dnd.properties to be discovered and validated")
                .contains("application-dnd.properties");
    }

    @Test
    void dndPropertiesOverrideSelectedValuesAndInheritDefaults() throws Exception {
        Properties defaults = PropertiesLoaderUtils.loadProperties(new ClassPathResource(DEFAULTS_FILE));
        Properties dnd = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application-dnd.properties"));

        CommandConfig config = bindStrictly(
                new MapConfigurationPropertySource(dnd),
                new MapConfigurationPropertySource(defaults)
        );

        // Overridden by application-dnd.properties
        assertThat(config.getTheme()).isEqualTo("dnd");
        assertThat(config.getCmdUser()).isEqualTo("player");
        assertThat(config.getCmdContainer()).isEqualTo("character");
        assertThat(config.getOptionType()).isEqualTo("campaign");
        assertThat(config.getReplyHeaderFoundContainer()).isEqualTo("Found Character:");
        assertThat(config.getOptionContainerAddSetActiveDescription()).isEqualTo("Set this character as active");

        // Inherited from command-defaults.properties
        assertThat(config.getOptionName()).isEqualTo("name");
        assertThat(config.getOptionContainerAddSetActive()).isEqualTo("set-active");
        assertThat(config.getCmdItem()).isEqualTo("item");
        assertThat(config.getDiscordChoiceLimit()).isEqualTo(25);
    }

    private static CommandConfig bindStrictly(ConfigurationPropertySource... sources) {
        Binder binder = new Binder(sources);
        return binder.bindOrCreate(
                PREFIX,
                Bindable.of(CommandConfig.class),
                new NoUnboundElementsBindHandler(BindHandler.DEFAULT)
        );
    }

    private static void assertAllFieldsPopulated(CommandConfig config, String sourceName) throws IllegalAccessException {
        for (Field field : CommandConfig.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                continue;
            }
            field.setAccessible(true);
            Object value = field.get(config);
            if (field.getType() == String.class) {
                assertThat((String) value)
                        .as("Field '%s' must be populated (non-blank) when binding %s", field.getName(), sourceName)
                        .isNotBlank();
            } else if (field.getType() == int.class || field.getType() == Integer.class) {
                assertThat(((Number) value).intValue())
                        .as("Field '%s' must be positive when binding %s", field.getName(), sourceName)
                        .isPositive();
            } else {
                assertThat(value)
                        .as("Field '%s' must not be null when binding %s", field.getName(), sourceName)
                        .isNotNull();
            }
        }
    }
}
