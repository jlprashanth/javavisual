package com.javavisual.interp.ts.feature

/**
 * The registry of unsupported features: the display names shown as "Not supported yet: <name>." Each one is a real
 * TypeScript feature the interpreter does not run yet (a later TS milestone adds it, and its name leaves this list) or never will.
 */
internal object Features {
    // Features of TS2 that stay out
    const val GENERICS = "generic arrow functions and type assertions with <>"
    const val FUNCTION_TYPES = "this kind of function type"
    const val TYPE_OPERATORS = "this kind of type (keyof, typeof, mapped, conditional, intersection)"
    const val INTERSECTION = "intersection types (&)"
    const val UTILITY_TYPES = "utility types such as Partial and Pick"
    const val TYPE_PREDICATES = "type predicates (x is T)"
    const val OVERLOADS = "function overloads"
    const val TEMPLATE_TYPES = "template literal types"
    const val ENUMS = "enums"
    const val TAGGED_TEMPLATES = "tagged templates"
    const val AS_CONST = "as const"
    const val SATISFIES = "satisfies"
    const val PRIVATE_NAMES = "private names (#)"
    const val DECORATORS = "decorators"
    const val ABSTRACT = "abstract classes"
    const val ACCESSORS = "getters and setters"
    const val CLASS_EXPRESSIONS = "class expressions"
    const val STATIC_BLOCKS = "static blocks"
    const val COMPUTED_MEMBERS = "computed class member names"
    const val INDEX_SIGNATURES_IN_CLASSES = "index signatures in classes"
    const val EXTEND_BUILTIN = "extending a built-in class such as Error"
    const val NAMESPACED_NEW = "new with a dotted name"
    const val ARRAY_HOLES = "empty slots in an array"
    const val NEW_ARRAY = "new Array(n) (an array with empty slots)"
    const val THIS_OUTSIDE_CLASS = "this outside a class"
    const val THIS_TYPE = "the this type"
    const val GENERATORS = "generators"
    const val OBJECTS_ERROR = "reading a member of an Error object"
    const val SUPER_ELSEWHERE = "super outside a constructor or a method of a class that extends another"
    const val NEW_UNSUPPORTED = "new with this kind of name"
    const val CALL_SIGNATURES = "call signatures in types"
    const val FUNCTION_METHODS = "call, apply and bind"
    const val OBJECT_STATICS = "this Object function"
    const val ARRAY_ITERATORS = "array iterators (keys, values, entries)"
    const val SPREAD_NON_ARRAY = "spreading something that is not an array, a string or an object"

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
    // Library names that are real but not modelled yet
    const val FUNCTIONS_AS_VALUES = "using a function as a value"
    const val RANDOM = "Math.random (it gives a different number each time)"
    const val CONSOLE_ERR = "console.error and console.warn (they write to the error stream)"

    /** Real global names that exist in Node but are not modelled: using one is "not supported", not "no such name". */
    val UNMODELLED_GLOBALS: Map<String, String> = mapOf(
        "Map" to "Map", "Set" to "Set", "WeakMap" to "WeakMap", "WeakSet" to "WeakSet",
        "Date" to "Date", "Promise" to PROMISES, "Symbol" to SYMBOL, "RegExp" to REGEX,
        "setTimeout" to TIMERS, "setInterval" to TIMERS, "clearTimeout" to TIMERS, "clearInterval" to TIMERS, "setImmediate" to TIMERS,
        "queueMicrotask" to PROMISES, "process" to "process", "require" to MODULES, "module" to MODULES, "exports" to MODULES,
        "Buffer" to "Buffer", "globalThis" to "globalThis", "Intl" to "Intl", "Reflect" to "Reflect", "Proxy" to "Proxy",
        "BigInt" to BIGINT, "Function" to "Function", "structuredClone" to "structuredClone", "fetch" to "fetch",
        "encodeURIComponent" to "encodeURIComponent", "decodeURIComponent" to "decodeURIComponent", "encodeURI" to "encodeURI",
        "decodeURI" to "decodeURI", "eval" to "eval", "URL" to "URL", "TextEncoder" to "TextEncoder", "TextDecoder" to "TextDecoder",
        "AbortController" to "AbortController", "performance" to "performance", "__dirname" to MODULES, "__filename" to MODULES,
        "Atomics" to "Atomics", "SharedArrayBuffer" to "SharedArrayBuffer", "ArrayBuffer" to "ArrayBuffer",
        "Uint8Array" to "typed arrays", "Int32Array" to "typed arrays", "Float64Array" to "typed arrays",
        "escape" to "escape", "unescape" to "unescape",
    )
}
