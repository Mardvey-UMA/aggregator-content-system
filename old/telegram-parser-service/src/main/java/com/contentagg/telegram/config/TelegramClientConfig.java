package com.contentagg.telegram.config;

import it.tdlight.Init;
import it.tdlight.Log;
import it.tdlight.Slf4JLogMessageHandler;
import it.tdlight.client.*;
import it.tdlight.jni.TdApi;
import it.tdlight.util.UnsupportedNativeLibraryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Paths;

@Configuration
public class TelegramClientConfig {

    private static final Logger log = LoggerFactory.getLogger(TelegramClientConfig.class);

    @Value("${telegram.api-id}")
    private int apiId;

    @Value("${telegram.api-hash}")
    private String apiHash;

    @Value("${telegram.phone-number}")
    private String phoneNumber;

    @Value("${telegram.session-path}")
    private String sessionPath;

    @Bean
    public SimpleTelegramClientFactory telegramClientFactory() throws UnsupportedNativeLibraryException {
        Init.init();
        Log.setLogMessageHandler(1, new Slf4JLogMessageHandler());

        log.info("TDLight library initialized");
        return new SimpleTelegramClientFactory();
    }

    @Bean
    public SimpleTelegramClient telegramClient(SimpleTelegramClientFactory factory) {
        APIToken apiToken = new APIToken(apiId, apiHash);

        TDLibSettings settings = TDLibSettings.create(apiToken);
        var sessionDir = Paths.get(sessionPath);
        settings.setDatabaseDirectoryPath(sessionDir.resolve("data"));
        settings.setDownloadedFilesDirectoryPath(sessionDir.resolve("downloads"));

        SimpleTelegramClientBuilder clientBuilder = factory.builder(settings);

        // Add authorization handler
        clientBuilder.addUpdateHandler(TdApi.UpdateAuthorizationState.class,
                this::onAuthorizationStateUpdated);

        // Authentication
        AuthenticationSupplier<?> authenticationData =
                AuthenticationSupplier.user(phoneNumber);

        SimpleTelegramClient client = clientBuilder.build(authenticationData);

        log.info("Telegram client created");
        return client;
    }

    private void onAuthorizationStateUpdated(TdApi.UpdateAuthorizationState update) {
        TdApi.AuthorizationState authorizationState = update.authorizationState;

        if (authorizationState instanceof TdApi.AuthorizationStateReady) {
            log.info("Telegram authorization successful!");
        } else if (authorizationState instanceof TdApi.AuthorizationStateClosing) {
            log.info("Telegram client closing...");
        } else if (authorizationState instanceof TdApi.AuthorizationStateClosed) {
            log.info("Telegram client closed");
        } else if (authorizationState instanceof TdApi.AuthorizationStateWaitPhoneNumber) {
            log.info("Waiting for phone number...");
        } else if (authorizationState instanceof TdApi.AuthorizationStateWaitCode) {
            log.info("Waiting for authorization code...");
        } else if (authorizationState instanceof TdApi.AuthorizationStateWaitPassword) {
            log.info("Waiting for password...");
        }
    }
}
