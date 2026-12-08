package com.botofholding.bot;

import com.botofholding.bot.Config.CommandConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"test", "dnd"})
@SpringBootTest
class DndProfileApplicationTests {

    @TestConfiguration
    static class TestConfig extends BotApplicationTests.TestConfig {
    }

    @Autowired
    private CommandConfig commandConfig;

    @Test
    void contextLoadsWithDndOverridesAndCommandDefaults() {
        // Overridden by application-dnd.properties
        assertThat(commandConfig.getTheme()).isEqualTo("dnd");
        assertThat(commandConfig.getCmdUser()).isEqualTo("player");
        assertThat(commandConfig.getCmdContainer()).isEqualTo("character");
        assertThat(commandConfig.getOptionType()).isEqualTo("campaign");
        assertThat(commandConfig.getReplyHeaderFoundContainer()).isEqualTo("Found Character:");

        // Inherited from command-defaults.properties
        assertThat(commandConfig.getOptionName()).isEqualTo("name");
        assertThat(commandConfig.getCmdItem()).isEqualTo("item");
        assertThat(commandConfig.getDiscordChoiceLimit()).isEqualTo(25);
    }
}
