package org.emiren.exambot.config;

import com.pengrad.telegrambot.TelegramBot;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

@Slf4j
@Configuration
public class AppConfig {
    private final Environment env; // todo строка вместо выбора ответов

    private String tokenFromProperties;

    @Autowired
    public AppConfig(Environment env) {
        this.env = env;
    }

    @Bean
    public TelegramBot telegramBot(){
        String value = env.getProperty("telegram.bot.token");
        log.info("Token from properties: {}", value);
        return new TelegramBot(value);
    }

    @Bean
    public String telegramToken(){
        return env.getProperty("telegram.bot.token");
    }



}
