package com.ai.chatbot

import com.ai.chatbot.support.TestContainersConfig
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
@Import(TestContainersConfig::class)
class AiChatbotApplicationTests {

    @Test
    fun contextLoads() {
    }
}
