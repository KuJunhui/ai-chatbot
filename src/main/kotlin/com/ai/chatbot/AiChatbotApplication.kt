package com.ai.chatbot

import io.github.cdimascio.dotenv.dotenv
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class AiChatbotApplication

fun main(args: Array<String>) {
    val dotenv = dotenv {
        ignoreIfMalformed = true
        ignoreIfMissing = true
    }
    System.setProperty("OPENAI_API_KEY", dotenv["OPENAI_API_KEY"])
    System.setProperty("JWT_SECRET_KEY", dotenv["JWT_SECRET_KEY"])

    runApplication<AiChatbotApplication>(*args)
}
