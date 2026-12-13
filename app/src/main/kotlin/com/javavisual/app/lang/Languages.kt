package com.javavisual.app.lang

import com.javavisual.interp.java.JavaRuntime
import com.javavisual.interp.ts.TsRuntime
import com.javavisual.trace.RuntimeRegistry

/** The only place in the app that names a concrete language runtime. */
fun buildRegistry(): RuntimeRegistry = RuntimeRegistry(listOf(JavaRuntime(), TsRuntime()))
