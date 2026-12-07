package com.kyant.backdrop

import org.intellij.lang.annotations.Language

sealed interface RuntimeShaderCache {

    fun obtainRuntimeShader(key: String, @Language("AGSL") string: String): RuntimeShader
}

/**
 * 进程级共享 RuntimeShader 编译缓存，避免相同 key 与源码的着色器在每个控件实例重复编译。
 */
internal object RuntimeShaderCacheImpl : RuntimeShaderCache {

    private val runtimeShaders = mutableMapOf<String, Pair<String, RuntimeShader>>()

    @Synchronized
    override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
        val cached = runtimeShaders[key]
        if (cached != null && cached.first == string) {
            return cached.second
        }
        return RuntimeShader(string).also { runtimeShaders[key] = string to it }
    }
}
