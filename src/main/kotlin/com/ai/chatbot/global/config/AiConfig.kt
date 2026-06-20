package com.ai.chatbot.global.config

import org.springframework.ai.chat.client.ChatClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AiConfig {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 도움이 되는 AI 어시스턴트입니다. 한국어로 응답해 주세요.")
            .build()
    }
}
