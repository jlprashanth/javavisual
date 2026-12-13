package com.javavisual.interp.ts.feature

/**
 * The registry of unsupported features: the display names shown as "Not supported yet: <name>." Each one is a real
 * TypeScript feature the interpreter does not run yet (a later TS milestone adds it, and its name leaves this list) or never will.
 */
internal object Features {
    // Built by TS2 (functions, closures, objects, arrays, classes, types)
    const val FUNCTIONS = "functions"
    const val ARROWS = "arrow functions"
    const val CLASSES = "classes"
    const val INTERFACES = "interfaces"
    const val TYPE_ALIASES = "type aliases"
    const val ARRAYS = "arrays"
    const val OBJECTS = "objects"
    const val DESTRUCTURING = "destructuring"
    const val SPREAD = "spread and rest"
    const val OPTIONAL_CHAINING = "optional chaining (?.)"
    const val GENERICS = "generics"
    const val TYPE_NAMES = "type names (interfaces, aliases, classes)"
    const val FUNCTION_TYPES = "function types"
    const val TYPE_OPERATORS = "this kind of type"
    const val THIS = "this"
    const val NEW = "new"
    const val PROPERTY_ASSIGN = "changing a property"
    const val ENUMS = "enums"
    const val TAGGED_TEMPLATES = "tagged templates"
    const val NON_NULL = "the non-null assertion (!)"
    const val AS_CONST = "as const"
    const val PRIVATE_NAMES = "private names (#)"
    const val DECORATORS = "decorators"

    // Built by TS2 or later (exceptions)
    const val TRY = "try, catch and finally"
    const val THROW_OTHER = "throwing something that is not an Error"
    const val NEW_ERROR_OUTSIDE_THROW = "an Error object that is not thrown at once"

    // Built by TS4 (async)
    const val ASYNC = "async and await"
    const val PROMISES = "Promises"
    const val TIMERS = "timers (setTimeout)"

    // Not planned in the course
    const val BIGINT = "bigint"
    const val SYMBOL = "symbol"
    const val REGEX = "regular expressions"
    const val MODULES = "import and export"
    const val NAMESPACES = "namespaces"
    const val DECLARE = "declare"
    const val DEBUGGER = "debugger"
    const val WITH = "with"
    const val DELETE = "delete"
    const val IN_OPERATOR = "the in operator"
    const val INSTANCEOF = "instanceof"
    const val FOR_IN = "for...in"
    const val FOR_OF_EXISTING = "for...of with a variable declared earlier"
    const val GENERATORS = "generators"

    // Library names that are real but not modelled yet
    const val FUNCTIONS_AS_VALUES = "using a function as a value"
    const val RANDOM = "Math.random (it gives a different number each time)"
    const val CONSOLE_ERR = "console.error and console.warn (they write to the error stream)"

    /** Real global names that exist in Node but are not modelled: using one is "not supported", not "no such name". */
    val UNMODELLED_GLOBALS: Map<String, String> = mapOf(
        "Array" to ARRAYS, "Object" to OBJECTS, "Map" to "Map", "Set" to "Set", "WeakMap" to "WeakMap", "WeakSet" to "WeakSet",
        "Date" to "Date", "JSON" to "JSON", "Promise" to PROMISES, "Symbol" to SYMBOL, "RegExp" to REGEX,
        "setTimeout" to TIMERS, "setInterval" to TIMERS, "clearTimeout" to TIMERS, "clearInterval" to TIMERS, "setImmediate" to TIMERS,
        "queueMicrotask" to PROMISES, "process" to "process", "require" to MODULES, "module" to MODULES, "exports" to MODULES,
        "Buffer" to "Buffer", "globalThis" to "globalThis", "Intl" to "Intl", "Reflect" to "Reflect", "Proxy" to "Proxy",
        "BigInt" to BIGINT, "Function" to FUNCTIONS, "structuredClone" to "structuredClone", "fetch" to "fetch",
        "encodeURIComponent" to "encodeURIComponent", "decodeURIComponent" to "decodeURIComponent", "encodeURI" to "encodeURI",
        "decodeURI" to "decodeURI", "eval" to "eval", "URL" to "URL", "TextEncoder" to "TextEncoder", "TextDecoder" to "TextDecoder",
        "AbortController" to "AbortController", "performance" to "performance", "__dirname" to MODULES, "__filename" to MODULES,
        "Atomics" to "Atomics", "SharedArrayBuffer" to "SharedArrayBuffer", "ArrayBuffer" to "ArrayBuffer",
        "Uint8Array" to "typed arrays", "Int32Array" to "typed arrays", "Float64Array" to "typed arrays",
        "escape" to "escape", "unescape" to "unescape",
    )
}
