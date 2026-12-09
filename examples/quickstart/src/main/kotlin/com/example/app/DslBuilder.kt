package com.example.app

import org.khorum.oss.konstellation.metaDsl.CoreDslBuilder

@DslMarker
annotation class AppDsl

@AppDsl
interface DslBuilder<T> : CoreDslBuilder<T> {
    override fun build(): T
}
