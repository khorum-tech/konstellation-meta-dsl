package com.example.app

fun main() {
    val config = databaseConfig {
        host = "localhost"
        port = 5432
        database = "myapp"
        ssl()
    }

    check(config == DatabaseConfig(host = "localhost", port = 5432, database = "myapp", ssl = true)) {
        "Quick start built $config"
    }
    println(config)
}
