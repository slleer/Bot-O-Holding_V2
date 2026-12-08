package com.botofholding.bot.Config;

import discord4j.core.DiscordClientBuilder;
import discord4j.core.GatewayDiscordClient;
import discord4j.core.object.presence.ClientPresence;
import discord4j.core.shard.ShardingStrategy;
import discord4j.discordjson.json.GatewayData;
import discord4j.gateway.GatewayClient;
import discord4j.gateway.GatewayOptions;
import discord4j.gateway.intent.Intent;
import discord4j.gateway.intent.IntentSet;
import discord4j.rest.request.DiscordWebResponse;
import discord4j.rest.request.Router;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises Discord4J's real {@code DiscordClientBuilder -> GatewayBootstrap.login()} pipeline
 * offline by stubbing only the network transport boundaries ({@link Router} and {@link GatewayClient}).
 * <p>
 * {@code BotApplicationTests} mocks {@code GatewayDiscordClient} directly, which bypasses Discord4J's
 * internal initialization (store, event dispatcher, reconnect/voice options, gateway resources, etc.).
 * Running the real login bootstrap here catches transitive runtime incompatibilities (such as
 * {@code NoClassDefFoundError} from Spring Boot / Reactor BOM upgrades) without coupling the test
 * to specific Discord4J internals like {@code ReconnectOptions} or {@code Backoff}.
 */
class Discord4JCompatibilityTest {

    // Syntactically valid (fake) Discord token: base64(userId).timestamp.hmac
    private static final String FAKE_TOKEN =
            Base64.getEncoder().encodeToString("123456789012345678".getBytes(StandardCharsets.UTF_8))
                    + ".AAAAAA.fake-signature-for-offline-test";

    @Test
    void gatewayBootstrapLoginInitializesCleanlyOffline() {
        Router mockRouter = Mockito.mock(Router.class);
        DiscordWebResponse mockResponse = Mockito.mock(DiscordWebResponse.class);
        Mockito.when(mockResponse.bodyToMono(Mockito.any())).thenAnswer(invocation -> {
            Class<?> targetType = invocation.getArgument(0);
            if (targetType == GatewayData.class) {
                return Mono.just(GatewayData.builder().url("wss://gateway.discord.gg").build());
            }
            return Mono.empty();
        });
        Mockito.when(mockRouter.exchange(Mockito.any())).thenReturn(mockResponse);

        GatewayClient mockGatewayClient = Mockito.mock(GatewayClient.class);
        Mockito.when(mockGatewayClient.execute(Mockito.anyString())).thenReturn(Mono.empty());
        Mockito.when(mockGatewayClient.dispatch()).thenReturn(Flux.never());
        Mockito.when(mockGatewayClient.stateEvents()).thenReturn(Flux.never());
        Mockito.when(mockGatewayClient.close(Mockito.anyBoolean())).thenReturn(Mono.empty());

        AtomicReference<GatewayOptions> capturedOptions = new AtomicReference<>();
        AtomicReference<Throwable> fatalSchedulerError = new AtomicReference<>();

        // Fatal JVM errors (like NoClassDefFoundError) on Reactor scheduler threads are reported
        // to the scheduler error handler instead of terminating Mono.block() immediately.
        Schedulers.onHandleError((thread, error) -> fatalSchedulerError.compareAndSet(null, error));
        GatewayDiscordClient client = null;
        try {
            try {
                client = DiscordClientBuilder.create(FAKE_TOKEN)
                        .build(routerOptions -> mockRouter)
                        .gateway()
                        .setSharding(ShardingStrategy.single())
                        .setEnabledIntents(IntentSet.of(
                                Intent.GUILD_MEMBERS, Intent.GUILD_PRESENCES, Intent.DIRECT_MESSAGES,
                                Intent.DIRECT_MESSAGE_TYPING, Intent.DIRECT_MESSAGE_REACTIONS, Intent.GUILD_MESSAGES))
                        .setInitialPresence(ignore -> ClientPresence.online())
                        .login(gatewayOptions -> {
                            capturedOptions.set(gatewayOptions);
                            return mockGatewayClient;
                        })
                        .block(Duration.ofSeconds(10));
            } catch (RuntimeException ex) {
                if (fatalSchedulerError.get() != null) {
                    throw new AssertionError(
                            "Fatal error on Reactor scheduler during Discord4J gateway login",
                            fatalSchedulerError.get());
                }
                throw ex;
            }

            assertThat(fatalSchedulerError.get())
                    .as("Unexpected fatal error on Reactor scheduler during Discord4J gateway login")
                    .isNull();
            assertThat(client).isNotNull();
            assertThat(capturedOptions.get()).isNotNull();
            assertThat(client.getEventDispatcher()).isNotNull();
            assertThat(client.getRestClient()).isNotNull();
        } finally {
            Schedulers.resetOnHandleError();
            if (client != null) {
                client.logout().block(Duration.ofSeconds(5));
            }
        }
    }
}
