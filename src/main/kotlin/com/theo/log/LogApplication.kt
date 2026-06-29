package com.theo.log

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaAuditing

@SpringBootApplication
@EnableJpaAuditing
class LogApplication

fun main(args: Array<String>) {
	runApplication<LogApplication>(*args)
}
