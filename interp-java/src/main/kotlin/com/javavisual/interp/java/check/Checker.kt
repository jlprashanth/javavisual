package com.javavisual.interp.java.check

import com.javavisual.interp.java.ast.Builtin
import com.javavisual.interp.java.ast.CatchClause
import com.javavisual.interp.java.ast.ClassDecl
import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.LiteralKind
import com.javavisual.interp.java.ast.MethodDecl
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.ast.TypeNode
import com.javavisual.interp.java.check.JType.BOOLEAN
import com.javavisual.interp.java.check.JType.CHAR
import com.javavisual.interp.java.check.JType.ERROR
import com.javavisual.interp.java.check.JType.INT
import com.javavisual.interp.java.check.JType.NULL
import com.javavisual.interp.java.check.JType.STRING
import com.javavisual.interp.java.check.JType.VOID
import com.javavisual.interp.java.eval.Arith
import com.javavisual.interp.java.eval.DivideByZero
import com.javavisual.interp.java.eval.RValue
import com.javavisual.interp.java.feature.Features
import com.javavisual.interp.java.feature.JdkNames
import com.javavisual.interp.java.lex.JavaWords
import com.javavisual.interp.java.lib.Format
import com.javavisual.interp.java.lib.CollLib
import com.javavisual.interp.java.lib.LibMethod
import com.javavisual.interp.java.lib.Library
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Span

/**
 * Static checks for levels J1a to J5: types, scopes, definite assignment, where `break` and
 * `continue` may stand, which method a call runs, what `return` may give, which code can run.
 * Writes what it learns onto the tree (types, constants, which variable a name means, which
 * method a call runs) so the evaluator does not ask again.
 */
internal class Checker(
    private val unit: CompilationUnit,
    /** The program has no place for an `import` (the assembled program of a `functions`-mode exercise). */
    private val noImportPlace: Boolean = false,
) {
    private val errors = ArrayList<Diagnostic>()
    private val unsupported = ArrayList<Diagnostic>()
    private val syntax = ArrayList<Diagnostic>()
    private val scopes = Scopes()
    private var flow = FlowState()
    private var nextSlot = 0

    /** A checked exception that the code being checked can throw, and where (J10). */
    private class Thrown(val cls: ClassInfo, val span: Span)

    /** The checked exceptions thrown so far by the `try` body being checked, innermost last; the bottom one is the method's own. */
    private val throwStack = ArrayList<ArrayList<Thrown>>()

    /** Every class of the program by name (J8a). `Main.count` and `Counter.make(1)` name members of one. */
    private val classes = LinkedHashMap<String, ClassInfo>()

    /** The class whose code is being checked. */
    private lateinit var cur: ClassInfo

    /** The place of the next static field among all static fields of the program. */
    private var nextStaticSlot = 0

    /** The starting value of a static field is being checked: it makes no steps, so a call or an assignment cannot stand in it. */
    private var inStaticInitializer = false

    /** The method being checked: what `return` may give, and whether instance members are out of reach. */
    private var currentReturn: JType = VOID
    private var inStatic = true
    private var inConstructor = false
    private var currentMethod: MethodDecl? = null

    /** The `final` fields the constructor being checked has given a value. */
    private val constructorAssigned = HashSet<VarSymbol>()

    /** A switch or loop being checked: what `break` and `continue` inside it can leave. */
    private class Target(val isLoop: Boolean, val label: String? = null, val labelLine: Int = 0) {
        /** The states at each `break` that leaves it, and at each `continue` that starts its next round. */
        val breaks = ArrayList<FlowState>()
        val continues = ArrayList<FlowState>()

        // For a loop: what was true when it was entered. Used for `final` variables (see closeLoop).
        var visible: Set<VarSymbol> = emptySet()
        var maybeAtEntry: Set<VarSymbol> = emptySet()
        var writesFrom: Int = 0
    }

    /** Innermost last. */
    private val targets = ArrayList<Target>()

    /** A first assignment to a `final` variable. Inside a loop it could run again. */
    private class FinalWrite(val symbol: VarSymbol, val span: Span, var reported: Boolean = false)

    private val finalWrites = ArrayList<FinalWrite>()

    /** Empty when the program can run. */
    fun check(): List<Diagnostic> {
        val infos = ArrayList<ClassInfo>()
        unit.libraryClasses = ExceptionClasses.build()
        for (decl in unit.classes) {
            val earlier = classes[decl.name]
            if (earlier != null) {
                errors.add(Messages.alreadyDeclared(decl.nameSpan, decl.name, earlier.decl.nameSpan.startLine))
                continue
            }
            val info = ClassInfo(decl)
            decl.info = info
            classes[decl.name] = info
            infos.add(info)
        }
        // The class whose `main` runs: `Main`, else the first class that has one.
        val hasMain = { c: ClassInfo -> !c.isInterface && c.decl.methods.any { it.name == "main" } }
        val entryClass = classes["Main"]?.takeIf(hasMain) ?: infos.firstOrNull(hasMain)
        unit.entry = entryClass?.decl
        val main = entryClass?.decl?.methods?.firstOrNull { it.name == "main" }
        val entry = main?.takeIf { isEntryPoint(it) }
        if (main == null) {
            errors.add(Messages.unknownMethod(unit.classes.first().nameSpan, "main", MAIN_SIGNATURE))
        } else if (entry == null) {
            errors.add(Messages.unknownMethod(main.nameSpan, "main", MAIN_SIGNATURE))
        }
        linkHierarchy(infos)
        for (info in infos) {
            cur = info
            declareMethods(info, entryClass, entry)
        }
        // A class's objects have the fields of its parents first, so a parent is declared before its children.
        val declared = HashSet<ClassInfo>()
        fun declareFieldsFirst(info: ClassInfo) {
            if (info.isLibrary || !declared.add(info)) return
            info.superclass?.let { declareFieldsFirst(it) }
            info.interfaces.forEach { declareFieldsFirst(it) }
            cur = info
            declareFields(info)
        }
        infos.forEach { declareFieldsFirst(it) }
        for (info in infos) {
            cur = info
            checkInitializers(info)
        }
        for (info in infos) {
            cur = info
            for (ctor in info.decl.constructors) method(ctor, isEntry = false)
            checkConstructorChains(info)
            checkBlankFinals(info)
            checkClassRules(info)
            for (method in info.decl.methods) {
                if (!method.hasBody) continue
                if (method === entry || method !== main || info !== entryClass) method(method, isEntry = method === entry)
            }
        }
        return when {
            // UNSUPPORTED wins over everything; a syntax error stands alone.
            unsupported.isNotEmpty() -> unsupported.distinctBy { it.feature }.take(MAX_UNSUPPORTED)
            syntax.isNotEmpty() -> listOf(syntax.first())
            else -> errors.sortedWith(compareBy({ it.span.startLine }, { it.span.startCol })).take(MAX_ERRORS)
        }
    }

    private fun isEntryPoint(main: MethodDecl): Boolean {
        val param = main.params.singleOrNull() ?: return false
        return "static" in main.modifiers && main.returnType.name == "void" && main.returnType.dims == 0 &&
            param.type.name == "String" && param.type.dims == 1
    }

    // ---- Inheritance and interfaces (J8b) ----

    /** Finds the parent class and the interfaces each class names; a name that is not a class of the program is reported. */
    private fun linkHierarchy(infos: List<ClassInfo>) {
        for (info in infos) {
            cur = info
            val decl = info.decl
            decl.superclass?.let { node ->
                if (node.name == "Object") return@let
                val parent = parentNamed(node) ?: return@let
                when {
                    parent.isInterface -> errors.add(Messages.useImplements(node.span, parent.name))
                    parent.isFinal -> errors.add(Messages.finalClass(node.span, parent.name))
                    else -> info.superclass = parent
                }
            }
            for (node in decl.interfaces) {
                if (node.name.removePrefix("java.util.").removePrefix("java.lang.") in JDK_INTERFACES) {
                    jdkInterface(info, node)
                    continue
                }
                if (node.name == "Object") {
                    errors.add(Messages.useExtends(node.span, "Object", decl.isInterface))
                    continue
                }
                val parent = parentNamed(node) ?: continue
                when {
                    !parent.isInterface -> errors.add(Messages.useExtends(node.span, parent.name, decl.isInterface))
                    parent !in info.interfaces -> info.interfaces.add(parent)
                }
            }
        }
        // A class that leads back to itself through its parents makes every search of the hierarchy go round forever: cut it open.
        fun reaches(from: ClassInfo, target: ClassInfo, seen: HashSet<ClassInfo>): Boolean {
            val parents = listOfNotNull(from.superclass) + from.interfaces
            return parents.any { it === target || (seen.add(it) && reaches(it, target, seen)) }
        }
        val cycle = infos.filter { reaches(it, it, HashSet()) }
        if (cycle.isNotEmpty()) {
            errors.add(Messages.cyclicInheritance(cycle.first().decl.nameSpan, cycle.first().name))
            for (info in cycle) {
                info.superclass = null
                info.interfaces.clear()
            }
        }
    }

    /** `implements Comparable<Person>` or `implements Comparator<Person>` (J9b): remembered on the class, with its type argument. */
    private fun jdkInterface(info: ClassInfo, node: TypeNode) {
        val name = node.name.removePrefix("java.util.").removePrefix("java.lang.")
        if (name == "Comparator" && !node.name.startsWith("java.util.")) requireTypeImport(name, node.span)
        if (!node.hasArgs || node.diamond) {
            if (node.diamond) errors.add(Messages.diamondOutsideNew(node.span)) else unsupported(node.span, RAW_TYPE)
            return
        }
        if (node.args.size != 1) {
            errors.add(Messages.wrongTypeArgumentCount(node.span, name, 1, node.args.size))
            return
        }
        val argument = typeArgument(node.args[0])
        if (argument == ERROR) return
        if (info.isInterface) {
            unsupported(node.span, "an interface that extends $name")
            return
        }
        info.jdkInterfaces.add(JType.Coll(name, listOf(argument)))
    }

    /** The class of the program a `extends` or `implements` names. A JDK class is not supported yet; anything else is not a type. */
    private fun parentNamed(node: TypeNode): ClassInfo? {
        classNamed(node.name, node.span)?.let { return it }
        val simple = node.name.substringAfterLast('.')
        if (simple in Features.MODELLED_CLASSES || simple in JdkNames.classes) {
            unsupported(node.span, "class $simple")
        } else {
            errors.add(Messages.unknownType(node.span, node.name, Similar.to(node.name, classes.keys + unit.libraryClasses.keys)))
        }
        return null
    }

    /**
     * The class of the program called [name], else the exception class of the JDK of that name (J10). One of the JDK needs its
     * `import` unless it is in `java.lang`, or the name is written in full (E029, as for `Arrays`).
     */
    private fun classNamed(name: String, span: Span): ClassInfo? {
        classes[name]?.let { return it }
        val simple = name.substringAfterLast('.')
        val info = unit.libraryClasses[simple]?.takeIf { it.isLibrary && it.name in ExceptionClasses.NAMES } ?: return null
        if (name.contains('.')) return info.takeIf { name == it.qualifiedName }
        val pkg = info.qualifiedName.substringBeforeLast('.')
        if (pkg != "java.lang" && !importedFrom(pkg, simple)) errors.add(Messages.needsImport(span, simple, info.qualifiedName, noImportPlace))
        return info
    }

    /** A method has a body if it is not abstract; an interface's method has one only if it is `default`. */
    private fun checkBodyForm(info: ClassInfo, method: MethodDecl, sym: MethodSym) {
        val problem = when {
            info.isInterface && method.hasBody && "default" !in method.modifiers && !method.isStatic -> BodyProblem.INTERFACE_HAS_BODY
            info.isInterface && !method.hasBody && "default" in method.modifiers -> BodyProblem.DEFAULT_NO_BODY
            !info.isInterface && method.hasBody && "abstract" in method.modifiers -> BodyProblem.ABSTRACT_HAS_BODY
            !info.isInterface && !method.hasBody && "abstract" !in method.modifiers -> BodyProblem.MISSING
            else -> return
        }
        errors.add(Messages.bodyProblem(method.nameSpan, sym.signature, problem))
    }

    /** What javac checks about a class and its parents: replaced methods, what a class that is not abstract must write, the parent's constructor. */
    private fun checkClassRules(info: ClassInfo) {
        checkOverrides(info)
        if (!info.isAbstract) checkImplementsAll(info)
        if (!info.isInterface) checkSuperConstructors(info)
    }

    private fun accessRank(modifiers: Set<String>): Int = when {
        "public" in modifiers -> 3
        "protected" in modifiers -> 2
        "private" in modifiers -> 0
        else -> 1
    }

    /** The methods of the parents and interfaces of [info] that a method with these parameters replaces. */
    private fun replaced(info: ClassInfo, name: String, params: List<JType>): List<MethodSym> {
        val found = ArrayList<MethodSym>()
        val parentClass = info.superclass?.classChain?.firstNotNullOfOrNull { c ->
            c.methods[name]?.firstOrNull { it.params == params && !it.isStatic && !it.decl.isPrivate }
        }
        if (parentClass != null) found.add(parentClass)
        for (i in info.allInterfaces) i.methods[name]?.firstOrNull { it.params == params && !it.isStatic }?.let { found.add(it) }
        return found
    }

    /**
     * The JDK interface (`Comparable`, `Comparator`) whose method a method of [info] with these parameters implements, or null:
     * `compareTo(T)` for `Comparable<T>`, `compare(T, T)` for `Comparator<T>`.
     */
    private fun jdkMethodReplaced(info: ClassInfo, name: String, params: List<JType>): String? {
        for (c in info.classChain + info.allInterfaces) {
            for (i in c.jdkInterfaces) {
                val arg = i.args.single()
                if (i.name == "Comparable" && name == "compareTo" && params == listOf(arg)) return "Comparable"
                if (i.name == "Comparator" && name == "compare" && params == listOf(arg, arg)) return "Comparator"
            }
        }
        return null
    }

    /** A method that replaces another: no weaker access, the same kind of return value, and not a `final` one. `@Override` needs something to replace. */
    private fun checkOverrides(info: ClassInfo) {
        for (method in info.decl.methods) {
            if (method.isStatic) continue
            val sym = info.methods[method.name]?.firstOrNull { it.decl === method } ?: continue
            if (ERROR in sym.params) continue
            val above = replaced(info, method.name, sym.params)
            val ofObject = !method.isPrivate && sym.params in OBJECT_METHODS[method.name].orEmpty()
            for (parent in above) {
                val owner = parent.decl.owner?.name ?: "its parent"
                if ("final" in parent.decl.modifiers) errors.add(Messages.overridesFinal(method.nameSpan, sym.signature, owner))
                if (accessRank(method.modifiers) < accessRank(parent.decl.modifiers)) {
                    val was = when (accessRank(parent.decl.modifiers)) {
                        3 -> "public"
                        2 -> "protected"
                        else -> "package"
                    }
                    errors.add(Messages.weakerAccess(method.nameSpan, sym.signature, owner, was))
                }
                val ours = method.returns
                val theirs = parent.decl.returns
                val fine = ours == theirs || ours == ERROR || theirs == ERROR ||
                    (ours.isReference && theirs.isReference && Types.refAssignable(ours, theirs))
                if (!fine) errors.add(Messages.badOverrideReturn(method.nameSpan, sym.signature, owner, theirs.display, ours.display))
            }
            val jdk = jdkMethodReplaced(info, method.name, sym.params)
            if (jdk != null) {
                if (accessRank(method.modifiers) < 3) errors.add(Messages.weakerAccess(method.nameSpan, sym.signature, jdk, "public"))
                if (method.returns != JType.INT && method.returns != ERROR) {
                    errors.add(Messages.badOverrideReturn(method.nameSpan, sym.signature, jdk, "int", method.returns.display))
                }
            }
            // `getMessage()` of an exception class (J10): public, and it gives back a String.
            val ofThrowable = info.isThrowable && !method.isPrivate && sym.params.isEmpty() && method.name in THROWABLE_METHODS
            if (ofThrowable) {
                if (accessRank(method.modifiers) < 3) errors.add(Messages.weakerAccess(method.nameSpan, sym.signature, "Throwable", "public"))
                if (method.returns != STRING && method.returns != ERROR) {
                    errors.add(Messages.badOverrideReturn(method.nameSpan, sym.signature, "Throwable", "String", method.returns.display))
                }
            }
            val override = method.overrideSpan
            if (override != null && above.isEmpty() && !ofObject && !ofThrowable && jdk == null) errors.add(Messages.nothingToOverride(override, sym.signature))
        }
    }

    /** A class that is not abstract has a body for every method it inherits without one. javac names the first it finds. */
    private fun checkImplementsAll(info: ClassInfo) {
        for (i in info.classChain.flatMap { it.jdkInterfaces }) {
            val arg = i.args.single()
            val (method, params) = if (i.name == "Comparable") "compareTo" to listOf(arg) else "compare" to listOf(arg, arg)
            val written = info.classChain.any { c -> c.methods[method].orEmpty().any { it.params == params && !it.isStatic && it.decl.hasBody } }
            if (!written) {
                errors.add(Messages.mustImplement(info.decl.nameSpan, info.name, "$method(${params.joinToString(", ") { it.display }})", i.name))
                return
            }
        }
        val missing = info.unimplemented().firstOrNull { it.params !in OBJECT_METHODS[it.decl.name].orEmpty() } ?: return
        val holder = missing.decl.owner ?: info
        errors.add(
            if (holder === info) Messages.mustBeAbstract(info.decl.nameSpan, info.name, missing.signature)
            else Messages.mustImplement(info.decl.nameSpan, info.name, missing.signature, holder.name),
        )
    }

    /** Every constructor that does not start with `this(...)` or `super(...)` calls the parent's constructor with nothing, which has to exist. */
    private fun checkSuperConstructors(info: ClassInfo) {
        val parent = info.superclass ?: return
        if (parent.constructors.isEmpty()) return
        val noArg = parent.constructors.firstOrNull { it.params.isEmpty() }
        val starting = info.decl.constructors.filter { it.body.statements.firstOrNull() !is Stmt.CtorCall }
        val spans = if (info.decl.constructors.isEmpty()) listOf(info.decl.nameSpan) else starting.map { it.nameSpan }
        for (span in spans) {
            if (noArg == null) {
                errors.add(Messages.noSuchVersion(span, parent.name, "", parent.constructors.joinToString(", ") { it.signature }))
            } else {
                checkAccess(noArg.decl.isPrivate, parent, span, noArg.signature)
            }
        }
    }

    /** Works out what each method and constructor of [info] takes and gives back, so a call can be checked before the body is. */
    private fun declareMethods(info: ClassInfo, entryClass: ClassInfo?, entry: MethodDecl?) {
        val first = info.decl
        for (method in first.methods + first.constructors) {
            method.owner = info
            method.thrown = method.throwsTypes.mapNotNull { node ->
                val type = resolveType(node)
                when {
                    type == ERROR -> null
                    type is JType.Obj && type.info.isThrowable -> type.info
                    else -> {
                        errors.add(Messages.wrongType(node.span, type.display, "Throwable"))
                        null
                    }
                }
            }
            val isVoid = method.returnType.name == "void" && method.returnType.dims == 0
            method.returns = if (isVoid) VOID else resolveType(method.returnType)
            method.frameName = when {
                method.isConstructor -> "new ${info.name}"
                method.isStatic && info === entryClass -> method.name
                else -> "${info.name}.${method.name}"
            }
            if (method === entry) {
                // The only parameter `main` has is `String[] args`, which cannot be used yet.
                val param = method.params.single()
                val symbol = VarSymbol(param.name, ERROR, param.span.startLine, param.isFinal, 0)
                symbol.isArrayParam = true
                method.paramSymbols = listOf(symbol)
                method.frameName = "main"
                continue
            }
            val symbols = ArrayList<VarSymbol>()
            for (param in method.params) {
                val type = resolveType(param.type)
                val earlier = symbols.firstOrNull { it.name == param.name }
                if (earlier != null) errors.add(Messages.alreadyDeclared(param.span, param.name, earlier.declLine))
                symbols.add(VarSymbol(param.name, type, param.span.startLine, param.isFinal, symbols.size))
            }
            method.paramSymbols = symbols
            method.paramTypes = symbols.map { it.type }
            val sym = MethodSym(method, method.isStatic)
            if (!method.isConstructor) checkBodyForm(info, method, sym)
            // `toString()`, `hashCode()` and `equals(Object)` replace a public method of Object: without `public` javac refuses them.
            if (!method.isConstructor && !method.isStatic && "public" !in method.modifiers && sym.params in OBJECT_METHODS[method.name].orEmpty()) {
                errors.add(Messages.weakerAccess(method.nameSpan, sym.signature))
            }
            val same = if (method.isConstructor) info.constructors else info.methods.getOrPut(method.name) { ArrayList() }
            val twin = same.firstOrNull { it.params == sym.params && ERROR !in sym.params }
            if (twin != null) errors.add(Messages.alreadyDeclared(method.nameSpan, sym.signature, twin.decl.nameSpan.startLine))
            same.add(sym)
        }
    }

    /** The fields of [info]: each one's type and place. Their starting values are checked later, when every class is known. */
    private fun declareFields(info: ClassInfo) {
        // The objects of this class start with the fields of the parent class (J8b); a field of the same name here hides the parent's.
        info.superclass?.let { info.instanceFields.addAll(it.instanceFields) }
        for (field in info.decl.fields) {
            val isStatic = "static" in field.modifiers
            val base = resolveType(field.type)
            for (d in field.declarators) {
                val type = withDims(base, d.extraDims)
                val earlier = info.fields[d.name]
                if (earlier != null) {
                    errors.add(Messages.alreadyDeclared(d.nameSpan, d.name, earlier.declLine))
                    continue
                }
                val slot = if (isStatic) nextStaticSlot++ else info.instanceFields.size
                val symbol = VarSymbol(d.name, type, d.nameSpan.startLine, "final" in field.modifiers, slot)
                symbol.isStatic = isStatic
                symbol.owner = info
                symbol.isPrivate = "private" in field.modifiers
                symbol.hasInitializer = d.init != null
                info.fields[d.name] = symbol
                if (!isStatic) info.instanceFields.add(symbol)
                d.symbol = symbol
            }
        }
    }

    /**
     * The starting values of the fields of [info], in the order they are written. A static one sees the static fields above it
     * (and no call and no assignment may stand in it: it makes no steps); an instance one sees the instance fields above it and
     * every static field.
     */
    private fun checkInitializers(info: ClassInfo) {
        flow = FlowState()
        scopes.push()
        val initializerThrows = ArrayList<Thrown>()
        throwStack.clear()
        throwStack.add(initializerThrows)
        val staticsAbove = HashSet<String>()
        val instanceAbove = HashSet<String>()
        for (field in info.decl.fields) {
            val isStatic = "static" in field.modifiers
            for (d in field.declarators) {
                val symbol = d.symbol
                val init = d.init
                inStatic = isStatic
                inStaticInitializer = isStatic
                inConstructor = false
                currentMethod = null
                info.fieldsInScope.clear()
                info.fieldsInScope.addAll(if (isStatic) staticsAbove else instanceAbove)
                // The other kind is in scope too: a static initializer that uses an instance field is told why it cannot.
                info.fieldsInScope.addAll(info.fields.values.filter { it.isStatic != isStatic }.map { it.name })
                if (symbol != null && init != null) {
                    initValue(init, symbol.type)
                    if (isStatic && init !is Expr.ArrayInit && assignable(init, symbol.type) && symbol.isFinal && !symbol.type.isBox) {
                        symbol.constant = init.constant?.let { Arith.cast(it, symbol.type) }
                    } else if (!isStatic && init !is Expr.ArrayInit) {
                        assignable(init, symbol.type)
                    }
                } else if (init != null) {
                    initValue(init, ERROR)
                }
                if (symbol != null) (if (isStatic) staticsAbove else instanceAbove).add(symbol.name)
            }
        }
        scopes.pop(info.decl.span.endLine)
        for (t in initializerThrows) errors.add(Messages.unreported(t.span, t.cls.name))
        throwStack.clear()
        inStaticInitializer = false
        info.allFieldsInScope = true
    }

    private fun method(method: MethodDecl, isEntry: Boolean) {
        flow = FlowState()
        nextSlot = 0
        finalWrites.clear()
        targets.clear()
        currentReturn = method.returns
        inStatic = method.isStatic
        inConstructor = method.isConstructor
        currentMethod = method
        inStaticInitializer = false
        constructorAssigned.clear()
        val errorsBefore = errors.size
        val thrown = ArrayList<Thrown>()
        throwStack.clear()
        throwStack.add(thrown)
        scopes.push()
        for (symbol in method.paramSymbols) {
            // A parameter whose name is already taken was reported once, in declareMethods.
            if (scopes.lookup(symbol.name) == null) scopes.declare(symbol)
            flow.assign(symbol)
            nextSlot++
        }
        block(method.body)
        scopes.pop(method.body.span.endLine)
        // A checked exception that is not caught must be named in the method's `throws`.
        for (t in thrown) if (method.thrown.none { t.cls.isSubclassOf(it) }) errors.add(Messages.unreported(t.span, t.cls.name))
        throwStack.clear()
        method.slotCount = nextSlot
        if (method.isConstructor) method.assignedFinals = constructorAssigned.toSet()
        // What is reachable is judged after the types are known (a constant `while (true)`), and
        // only for a method whose body made sense; javac does the same.
        if (errors.size == errorsBefore || isEntry) Reachability(errors).method(method)
    }

    // ---- Statements ----

    private fun block(block: Stmt.Block) {
        scopes.push()
        statements(block.statements)
        scopes.pop(block.span.endLine)
    }

    private fun statements(list: List<Stmt>) {
        for (s in list) statement(s)
    }

    private fun statement(s: Stmt) {
        when (s) {
            is Stmt.Block -> block(s)
            is Stmt.LocalVar -> localVar(s)
            is Stmt.ExprStmt -> expr(s.expr)
            is Stmt.If -> ifStatement(s)
            is Stmt.Switch -> switchStatement(s)
            is Stmt.While -> whileStatement(s, null, 0)
            is Stmt.DoWhile -> doWhileStatement(s, null, 0)
            is Stmt.For -> forStatement(s, null, 0)
            is Stmt.ForEach -> forEachStatement(s, null, 0)
            is Stmt.Labeled -> labeledStatement(s)
            is Stmt.Break -> breakStatement(s)
            is Stmt.Continue -> continueStatement(s)
            is Stmt.Return -> returnStatement(s)
            is Stmt.CtorCall -> ctorCall(s)
            is Stmt.Throw -> throwStatement(s)
            is Stmt.Try -> tryStatement(s)
            is Stmt.Empty -> {}
        }
    }

    // ---- Exceptions (J10) ----

    /** A checked exception can be thrown here: the nearest `try` that catches it, or the method's `throws`, must take it. */
    private fun thrownHere(cls: ClassInfo, span: Span) {
        if (cls.isUnchecked || !cls.isThrowable) return
        throwStack.lastOrNull()?.add(Thrown(cls, span))
    }

    /** `throw value;` The value must be a `Throwable`; what it can throw is its class (or, for a `catch` variable that is not changed, what the `try` could throw). */
    private fun throwStatement(s: Stmt.Throw) {
        val type = value(s.value)
        when {
            type == ERROR || type == NULL -> {}
            type is JType.Obj && type.info.isThrowable -> {
                val variable = (strip(s.value) as? Expr.Name)?.symbol
                if (variable != null && variable.isCatchParam) variable.rethrowSites.add(s.span) else thrownHere(type.info, s.span)
            }
            else -> errors.add(Messages.wrongType(s.value.span, type.display, "Throwable"))
        }
        flow = FlowState.dead()
    }

    /**
     * `try`, its `catch` clauses and its `finally`. Definite assignment follows JLS 16.2.15: a `catch` starts with what was known
     * before the `try`; after the statement a variable has a value when every way out of the body and the catches gives it one, or
     * when the `finally` does.
     */
    private fun tryStatement(s: Stmt.Try) {
        val entry = flow.copy()
        val body = ArrayList<Thrown>()
        throwStack.add(body)
        block(s.block)
        throwStack.removeAt(throwStack.lastIndex)
        val ends = ArrayList<FlowState>()
        ends.add(flow)
        val maybeAssigned = HashSet(flow.maybe)
        val earlier = ArrayList<ClassInfo>()
        for (c in s.catches) {
            flow = entry.copy().also { it.maybe.addAll(maybeAssigned) }
            val mine = catchClause(c, body, earlier)
            ends.add(flow)
            maybeAssigned.addAll(flow.maybe)
            earlier.addAll(mine)
        }
        // What the body throws and no catch takes goes on to whatever surrounds this statement.
        for (t in body) if (earlier.none { t.cls.isSubclassOf(it) }) throwStack.lastOrNull()?.add(t)
        var after = ends.drop(1).fold(ends.first()) { a, b -> FlowState.join(a, b) }
        val finallyBlock = s.finallyBlock
        if (finallyBlock != null) {
            flow = entry.copy().also { it.maybe.addAll(maybeAssigned) }
            block(finallyBlock)
            val inFinally = flow
            after = when {
                inFinally.dead -> FlowState.dead()
                after.dead -> after
                else -> FlowState(HashSet(after.assigned).apply { addAll(inFinally.assigned) }, HashSet(after.maybe).apply { addAll(inFinally.maybe) })
            }
        }
        flow = after
    }

    /** One `catch (A | B e) { ... }`. Gives back the classes it catches. [body] is what the `try` can throw; [earlier] the classes the clauses above catch. */
    private fun catchClause(c: CatchClause, body: List<Thrown>, earlier: List<ClassInfo>): List<ClassInfo> {
        scopes.push()
        val mine = ArrayList<ClassInfo>()
        for (node in c.types) {
            val type = resolveType(node)
            if (type == ERROR) continue
            if (type !is JType.Obj || !type.info.isThrowable) {
                errors.add(Messages.wrongType(node.span, type.display, "Throwable"))
                continue
            }
            val info = type.info
            val related = mine.firstOrNull { info.isSubclassOf(it) || it.isSubclassOf(info) }
            val covered = earlier.firstOrNull { info.isSubclassOf(it) }
            when {
                related != null -> {
                    val (child, parent) = if (info.isSubclassOf(related)) info to related else related to info
                    errors.add(Messages.relatedAlternatives(node.span, child.name, parent.name))
                }
                covered != null -> errors.add(Messages.alreadyCaught(node.span, covered.name, info.name))
                !info.isUnchecked && !(info.isLibrary && (info.name == "Exception" || info.name == "Throwable")) &&
                    body.none { it.cls.isSubclassOf(info) || info.isSubclassOf(it.cls) } -> errors.add(Messages.neverThrown(node.span, info.name))
            }
            mine.add(info)
        }
        c.classes = mine
        val type: JType = when (mine.size) {
            0 -> ERROR
            1 -> mine[0].type
            else -> commonParent(mine).type
        }
        val existing = scopes.lookup(c.name)
        if (existing != null) errors.add(Messages.alreadyDeclared(c.nameSpan, c.name, existing.declLine))
        val symbol = VarSymbol(c.name, type, c.nameSpan.startLine, mine.size > 1, nextSlot++)
        symbol.isCatchParam = true
        scopes.declare(symbol)
        c.symbol = symbol
        flow.assign(symbol)
        block(c.body)
        // `throw e;` throws what the `try` could (not just the type of `e`) when `e` is never changed.
        for (site in symbol.rethrowSites) {
            if (symbol.reassigned) {
                mine.forEach { thrownHere(it, site) }
                continue
            }
            for (t in body) {
                when {
                    earlier.any { t.cls.isSubclassOf(it) } -> {}
                    mine.any { t.cls.isSubclassOf(it) } -> thrownHere(t.cls, site)
                    mine.any { it.isSubclassOf(t.cls) } -> mine.filter { it.isSubclassOf(t.cls) }.forEach { thrownHere(it, site) }
                }
            }
        }
        scopes.pop(c.body.span.endLine)
        return mine
    }

    /** The nearest class that every one of [classes] is a kind of. */
    private fun commonParent(classes: List<ClassInfo>): ClassInfo =
        classes[0].classChain.first { candidate -> classes.all { it.isSubclassOf(candidate) } }

    /** `this(args);` or `super(args);`: it must be the first statement of a constructor, and name a constructor of the class or of its parent. */
    private fun ctorCall(s: Stmt.CtorCall) {
        // Nothing of the new object can be used in the arguments yet, as in Java.
        val wasStatic = inStatic
        inStatic = true
        val args = s.args.map { value(it) }
        inStatic = wasStatic
        val method = currentMethod
        val keyword = if (s.isSuper) "super" else "this"
        if (!inConstructor || method == null || method.body.statements.firstOrNull() !== s) {
            errors.add(Messages.thisCallNotFirst(s.keywordSpan, keyword))
            return
        }
        if (args.any { it == ERROR }) return
        val given = args.joinToString(", ") { it.display }
        val owner = if (s.isSuper) cur.superclass else cur
        // The parent that writes no constructor (and `Object`) has the empty one Java adds: it takes nothing.
        if (owner == null || owner.constructors.isEmpty()) {
            if (args.isNotEmpty()) errors.add(Messages.noSuchVersion(s.span, owner?.name ?: "Object", given, "${owner?.name ?: "Object"}()"))
            return
        }
        val candidates = owner.constructors
        val chosen = Overloads.resolve(candidates, args)
        if (chosen == null) {
            // `super(message, cause)` is real Java that is not run yet.
            if (owner.isLibrary && args.any { it is JType.Obj && it.info.isThrowable }) {
                unsupported(s.span, "an exception made with a cause")
            } else {
                errors.add(Messages.noSuchVersion(s.span, owner.name, given, candidates.joinToString(", ") { it.signature }))
            }
            return
        }
        if (s.isSuper) checkAccess(chosen.decl.isPrivate, owner, s.span, chosen.signature)
        s.target = chosen.decl
        chosen.decl.thrown.forEach { thrownHere(it, s.span) }
    }

    /** `Counter() { this(1); }` and `Counter(int n) { this(); }`: constructors that call each other round and round never end. */
    private fun checkConstructorChains(info: ClassInfo) {
        for (ctor in info.decl.constructors) {
            val seen = HashSet<MethodDecl>()
            var at: MethodDecl? = ctor
            while (at != null && seen.add(at)) {
                val call = at.body.statements.firstOrNull() as? Stmt.CtorCall
                // `super(...)` goes to a parent's constructor, which cannot lead back here.
                at = if (call?.isSuper == false) call.target else null
            }
            if (at != null) {
                // One report for the class, as javac gives one.
                errors.add(Messages.constructorCallsItself((ctor.body.statements.first() as Stmt.CtorCall).keywordSpan))
                return
            }
        }
    }

    /** A `final` field with no starting value has to get one in every constructor that does not hand over to another with `this(...)`. */
    private fun checkBlankFinals(info: ClassInfo) {
        val blank = info.instanceFields.filter { it.isFinal && !it.hasInitializer }
        if (blank.isEmpty()) return
        if (info.decl.constructors.isEmpty()) {
            for (field in blank) errors.add(Messages.finalFieldNotSet(info.decl.nameSpan, field.name))
            return
        }
        for (ctor in info.decl.constructors) {
            if ((ctor.body.statements.firstOrNull() as? Stmt.CtorCall)?.isSuper == false) continue
            val close = ctor.body.span
            val brace = Span(close.endLine, maxOf(close.endCol - 1, 1), close.endLine, close.endCol)
            for (field in blank) if (field !in ctor.assignedFinals) errors.add(Messages.finalFieldNotSet(brace, field.name))
        }
    }

    private fun localVar(s: Stmt.LocalVar) {
        val base = resolveType(s.type)
        for (d in s.declarators) {
            val type = withDims(base, d.extraDims)
            val existing = scopes.lookup(d.name)
            if (existing != null) {
                errors.add(Messages.alreadyDeclared(d.nameSpan, d.name, existing.declLine))
                d.init?.let { initValue(it, ERROR) }
                continue
            }
            // In scope from here on, also inside its own initializer, where it has no value yet.
            val symbol = VarSymbol(d.name, type, d.nameSpan.startLine, s.isFinal, nextSlot++)
            scopes.declare(symbol)
            d.symbol = symbol
            val init = d.init ?: continue
            initValue(init, type)
            if (init !is Expr.ArrayInit && assignable(init, type) && s.isFinal && !type.isBox) {
                symbol.constant = init.constant?.let { Arith.cast(it, type) }
            }
            flow.assign(symbol)
        }
    }

    /** [base] with [dims] pairs of `[]` added: `int` and 2 give `int[][]`. */
    private fun withDims(base: JType, dims: Int): JType {
        if (base == ERROR) return ERROR
        var type = base
        repeat(dims) { type = JType.Arr(type) }
        return type
    }

    /**
     * What stands after `=` in a declaration of a variable of type [type]: an expression, or a
     * `{...}` list, which only an array can take. [ERROR]: the type is wrong already, only look inside.
     */
    private fun initValue(init: Expr, type: JType) {
        if (init is Expr.ArrayInit) arrayList(init, type) else value(init)
    }

    /** Checks the elements of `{...}` against the element type of [type]; a list inside it is for the array inside the array. */
    private fun arrayList(list: Expr.ArrayInit, type: JType) {
        list.jtype = type
        if (type != ERROR && type !is JType.Arr) {
            errors.add(Messages.listNeedsArray(list.span, type.display))
            list.jtype = ERROR
        }
        val element = (list.jtype as? JType.Arr)?.element ?: ERROR
        for (item in list.elements) {
            if (item is Expr.ArrayInit) {
                arrayList(item, element)
            } else {
                value(item)
                if (element != ERROR) assignable(item, element)
            }
        }
    }

    private fun ifStatement(s: Stmt.If) {
        val (whenTrue, whenFalse) = condition(s.condition)
        flow = whenTrue
        branch(s.thenBranch)
        val afterThen = flow
        flow = whenFalse
        s.elseBranch?.let { branch(it) }
        flow = FlowState.join(afterThen, flow)
    }

    /** The statement an `if` or a loop controls. Java allows a declaration there only inside a block. */
    private fun branch(s: Stmt) {
        if (s is Stmt.LocalVar) syntax.add(Messages.declarationNotAllowed(s.span))
        statement(s)
    }

    /** Checks an expression that must be boolean and gives the states for when it is true and when it is false. */
    private fun condition(e: Expr): Pair<FlowState, FlowState> {
        val states = cond(e)
        if (e.jtype.prim != BOOLEAN && e.jtype != ERROR) {
            val core = strip(e)
            errors.add(Messages.conditionNotBoolean(e.span, e.jtype.display, core is Expr.Assign && core.op == "="))
        }
        return states
    }

    private fun switchStatement(s: Stmt.Switch) {
        val shown = value(s.selector)
        // A wrapper is unboxed. Java accepts a byte or short selector as well.
        val selector = shown.prim
        val allowed = selector == INT || selector == CHAR || selector == STRING || selector == JType.BYTE || selector == JType.SHORT
        if (!allowed && selector != ERROR) {
            errors.add(Messages.wrongType(s.selector.span, shown.display, "int, char or String"))
        }
        val entry = flow.copy()
        val target = Target(isLoop = false)
        targets.add(target)
        scopes.push()
        val seen = HashSet<Any>()
        var hasDefault = false
        var fallIn = FlowState.dead()
        for (group in s.groups) {
            for (label in group.labels) {
                val v = label.value
                if (v == null) {
                    if (hasDefault) errors.add(Messages.appearsTwice(label.span, "default"))
                    hasDefault = true
                    continue
                }
                val key = caseKey(v, selector) ?: continue
                if (!seen.add(key)) errors.add(Messages.appearsTwice(label.span, "case " + Format.show(v.constant!!)))
            }
            flow = FlowState.join(entry, fallIn)
            statements(group.body)
            fallIn = flow
        }
        scopes.pop(s.span.endLine)
        targets.removeAt(targets.lastIndex)
        var after = joinAll(fallIn, target.breaks)
        if (!hasDefault) after = FlowState.join(after, entry)
        flow = after
    }

    /** Checks one `case` value against the selector's type. The key is what makes two labels the same. */
    private fun caseKey(v: Expr, selector: JType): Any? {
        val type = value(v)
        if (type == ERROR || selector == ERROR) return null
        val constant = v.constant
        if (constant == null) {
            errors.add(Messages.wrongType(v.span, "A value that can change", "a fixed value"))
            return null
        }
        val code = when (constant) {
            is RValue.IntV -> constant.v
            is RValue.CharV -> constant.v.code
            is RValue.ShortV -> constant.v.toInt()
            is RValue.ByteV -> constant.v.toInt()
            else -> null
        }
        return when {
            selector == STRING && constant is RValue.StrV -> constant.text
            selector == INT && code != null -> code
            selector == CHAR && constant is RValue.CharV -> code
            selector == CHAR && code != null && Types.constantFits(constant, CHAR) -> code
            (selector == JType.BYTE || selector == JType.SHORT) && code != null && Types.constantFits(constant, selector) -> code
            selector == STRING || selector.isNumeric -> {
                val lossy = type.isNumeric && selector.isNumeric
                errors.add(
                    if (lossy) Messages.needsCast(v.span, type.display, selector.display)
                    else Messages.wrongType(v.span, type.display, selector.display),
                )
                null
            }
            else -> null
        }
    }

    // ---- Loops, break, continue ----

    private fun whileStatement(s: Stmt.While, label: String?, labelLine: Int) {
        val target = openLoop(label, labelLine)
        val (whenTrue, whenFalse) = condition(s.condition)
        flow = whenTrue
        branch(s.body)
        closeLoop(target, joinAll(flow, target.continues))
        flow = joinAll(whenFalse, target.breaks)
    }

    private fun doWhileStatement(s: Stmt.DoWhile, label: String?, labelLine: Int) {
        val target = openLoop(label, labelLine)
        branch(s.body)
        flow = joinAll(flow, target.continues)
        val (whenTrue, whenFalse) = condition(s.condition)
        closeLoop(target, whenTrue)
        flow = joinAll(whenFalse, target.breaks)
    }

    private fun forStatement(s: Stmt.For, label: String?, labelLine: Int) {
        // The variables of the init part are in scope for the whole loop and gone after it.
        scopes.push()
        statements(s.init)
        val target = openLoop(label, labelLine)
        val test = s.condition
        // No condition is the same as `true`: only a break ends the loop.
        val (whenTrue, whenFalse) = if (test == null) flow.copy() to FlowState.dead() else condition(test)
        flow = whenTrue
        branch(s.body)
        flow = joinAll(flow, target.continues)
        for (update in s.update) expr(update)
        closeLoop(target, flow)
        flow = joinAll(whenFalse, target.breaks)
        scopes.pop(s.span.endLine)
    }

    /** `for (int x : numbers)`: the variable is new in every round and holds a copy of one element. */
    private fun forEachStatement(s: Stmt.ForEach, label: String?, labelLine: Int) {
        scopes.push()
        val values = value(s.iterable)
        val element = when {
            values == ERROR -> ERROR
            values is JType.Arr -> values.element
            values is JType.Coll && Colls.isIterable(values) -> Colls.elementOf(values)
            else -> {
                errors.add(Messages.forEachNeedsArray(s.iterable.span, values.display))
                ERROR
            }
        }
        val declared = resolveType(s.type)
        // What the array holds must go into the variable: `for (long x : ints)` is fine, `for (int x : longs)` is not.
        if (element != ERROR && declared != ERROR) fits(element, declared, s.iterable.span, null)
        // When there is no element left the loop ends with the state it had before the first round.
        val whenDone = flow.copy()
        val target = openLoop(label, labelLine)
        val existing = scopes.lookup(s.name)
        if (existing != null) errors.add(Messages.alreadyDeclared(s.nameSpan, s.name, existing.declLine))
        val symbol = VarSymbol(s.name, declared, s.nameSpan.startLine, s.isFinal, nextSlot++)
        scopes.declare(symbol)
        s.symbol = symbol
        flow.assign(symbol)
        branch(s.body)
        closeLoop(target, joinAll(flow, target.continues))
        flow = joinAll(whenDone, target.breaks)
        scopes.pop(s.span.endLine)
    }

    /** From here on `break` and `continue` have this loop to leave. */
    private fun openLoop(label: String?, labelLine: Int): Target {
        val target = Target(isLoop = true, label = label, labelLine = labelLine)
        target.visible = scopes.visibleSymbols().toHashSet()
        target.maybeAtEntry = HashSet(flow.maybe)
        target.writesFrom = finalWrites.size
        targets.add(target)
        return target
    }

    /**
     * [back] is the state in which the loop goes round again. A `final` variable from outside
     * the loop that got its value inside it would get a second one in the next round.
     */
    private fun closeLoop(target: Target, back: FlowState) {
        targets.removeAt(targets.lastIndex)
        if (back.dead) return
        for (i in target.writesFrom until finalWrites.size) {
            val write = finalWrites[i]
            val symbol = write.symbol
            if (write.reported || symbol !in target.visible || symbol in target.maybeAtEntry || symbol !in back.maybe) continue
            errors.add(Messages.finalCannotChange(write.span, symbol.name))
            write.reported = true
        }
    }

    private fun joinAll(first: FlowState, others: List<FlowState>): FlowState {
        var joined = first
        for (state in others) joined = FlowState.join(joined, state)
        return joined
    }

    /** `name:` in front of a statement. Level J2 has labels on loops only. */
    private fun labeledStatement(s: Stmt.Labeled) {
        val line = s.labelSpan.startLine
        targets.firstOrNull { it.label == s.label }?.let {
            errors.add(Messages.alreadyDeclared(s.labelSpan, s.label, it.labelLine))
        }
        when (val body = s.body) {
            is Stmt.While -> whileStatement(body, s.label, line)
            is Stmt.DoWhile -> doWhileStatement(body, s.label, line)
            is Stmt.For -> forStatement(body, s.label, line)
            is Stmt.ForEach -> forEachStatement(body, s.label, line)
            else -> {
                unsupported(s.labelSpan, LABEL_NOT_ON_LOOP)
                statement(body)
            }
        }
    }

    private fun breakStatement(s: Stmt.Break) {
        val label = s.label
        val target = if (label == null) targets.lastOrNull() else targets.lastOrNull { it.label == label }
        when {
            target != null -> {
                target.breaks.add(flow.copy())
                flow = FlowState.dead()
            }
            label == null -> errors.add(Messages.breakOutside(s.span))
            else -> errors.add(Messages.noSuchLabel(s.span, "break", label))
        }
    }

    private fun continueStatement(s: Stmt.Continue) {
        val label = s.label
        val target = if (label == null) targets.lastOrNull { it.isLoop } else targets.lastOrNull { it.label == label }
        when {
            target != null -> {
                target.continues.add(flow.copy())
                flow = FlowState.dead()
            }
            label == null -> errors.add(Messages.continueOutside(s.span))
            else -> errors.add(Messages.noSuchLabel(s.span, "continue", label))
        }
    }

    /** `return;` and `return value;`: what the method gives back must be what its header says. */
    private fun returnStatement(s: Stmt.Return) {
        val expected = currentReturn
        val value = s.value
        when {
            value == null -> if (expected != VOID && expected != ERROR) errors.add(Messages.mustReturnValue(s.span, expected.display))
            expected == VOID -> {
                expr(value)
                errors.add(if (inConstructor) Messages.constructorReturnsValue(s.span) else Messages.voidReturnsValue(s.span))
            }
            else -> {
                value(value)
                assignable(value, expected)
            }
        }
        flow = FlowState.dead()
    }

    // ---- Expressions ----

    /** Checks an expression whose value is used. A void call has none. */
    private fun value(e: Expr): JType {
        val type = expr(e)
        if (type != VOID) return type
        val core = strip(e)
        errors.add(Messages.voidHasNoValue(e.span, (core as? Expr.Call)?.name ?: "This"))
        e.jtype = ERROR
        return ERROR
    }

    private fun expr(e: Expr): JType {
        if (isLogical(e)) {
            val (whenTrue, whenFalse) = cond(e)
            flow = FlowState.join(whenTrue, whenFalse)
            return e.jtype
        }
        val type = when (e) {
            is Expr.Literal -> literal(e, negated = false)
            is Expr.Name -> name(e)
            is Expr.Paren -> expr(e.inner).also { e.constant = e.inner.constant }
            is Expr.Unary -> unary(e)
            is Expr.IncDec -> incDec(e)
            is Expr.Binary -> binary(e)
            is Expr.Assign -> assign(e)
            is Expr.Conditional -> conditional(e)
            is Expr.Cast -> cast(e)
            is Expr.Select -> select(e)
            is Expr.Call -> call(e)
            is Expr.Index -> index(e)
            is Expr.NewArray -> newArray(e)
            is Expr.NewObject -> newObject(e)
            is Expr.This -> thisValue(e)
            is Expr.Super -> superValue(e)
            is Expr.InstanceOf -> instanceOf(e)
            is Expr.ArrayInit -> {
                // A list only stands after `=` in a declaration or inside another list; the parser sees to that.
                arrayList(e, ERROR)
                ERROR
            }
        }
        e.jtype = type
        return type
    }

    private fun isLogical(e: Expr): Boolean =
        (e is Expr.Binary && (e.op == "&&" || e.op == "||")) || (e is Expr.Unary && e.op == "!")

    /**
     * Checks an expression and gives two states: what is known when it is true, and when it is
     * false. `a && b` only runs `b` when `a` is true, so the two can differ.
     */
    private fun cond(e: Expr): Pair<FlowState, FlowState> {
        when {
            e is Expr.Paren -> {
                val states = cond(e.inner)
                e.jtype = e.inner.jtype
                e.constant = e.inner.constant
                return states
            }
            e is Expr.Unary && e.op == "!" -> {
                val (whenTrue, whenFalse) = cond(e.operand)
                val operand = notVoid(e.operand)
                e.jtype = when (operand.prim) {
                    BOOLEAN, ERROR -> operand.prim
                    else -> {
                        errors.add(Messages.badOperand(e.span, "!", operand.display))
                        ERROR
                    }
                }
                e.constant = (e.operand.constant as? RValue.BoolV)?.let { RValue.BoolV(!it.v) }
                return whenFalse to whenTrue
            }
            e is Expr.Binary && (e.op == "&&" || e.op == "||") -> {
                val and = e.op == "&&"
                val (leftTrue, leftFalse) = cond(e.left)
                val left = notVoid(e.left)
                flow = if (and) leftTrue else leftFalse
                val (rightTrue, rightFalse) = cond(e.right)
                val right = notVoid(e.right)
                e.jtype = binaryType(e.op, left, right, e.span)
                val l = e.left.constant as? RValue.BoolV
                val r = e.right.constant as? RValue.BoolV
                e.constant = if (l != null && r != null) RValue.BoolV(if (and) l.v && r.v else l.v || r.v) else null
                return if (and) rightTrue to FlowState.join(leftFalse, rightFalse) else FlowState.join(leftTrue, rightTrue) to rightFalse
            }
            else -> {
                value(e)
                val constant = e.constant as? RValue.BoolV
                return when (constant?.v) {
                    true -> flow.copy() to FlowState.dead()
                    false -> FlowState.dead() to flow.copy()
                    null -> flow.copy() to flow.copy()
                }
            }
        }
    }

    /** The type of an operand that [cond] has already checked, with a void call reported. */
    private fun notVoid(e: Expr): JType {
        if (e.jtype != VOID) return e.jtype
        errors.add(Messages.voidHasNoValue(e.span, (strip(e) as? Expr.Call)?.name ?: "This"))
        e.jtype = ERROR
        return ERROR
    }

    private fun literal(e: Expr.Literal, negated: Boolean): JType = when (e.kind) {
        LiteralKind.INT -> {
            val v = e.text.toLongOrNull()
            when {
                v != null && v <= Int.MAX_VALUE -> typed(e, RValue.IntV(v.toInt()))
                // 2147483648 is allowed only as -2147483648.
                v == 2147483648L && negated -> typed(e, RValue.IntV(Int.MIN_VALUE))
                else -> {
                    errors.add(Messages.tooLargeForInt(e.span))
                    ERROR
                }
            }
        }
        LiteralKind.LONG -> {
            val digits = e.text.dropLast(1)
            val v = digits.toLongOrNull()
            when {
                v != null -> typed(e, RValue.LongV(v))
                digits == "9223372036854775808" && negated -> typed(e, RValue.LongV(Long.MIN_VALUE))
                else -> {
                    errors.add(Messages.tooLargeForLong(e.span))
                    ERROR
                }
            }
        }
        LiteralKind.FLOAT -> typed(e, RValue.FloatV(e.text.trimEnd('f', 'F').toFloatOrNull() ?: 0f))
        LiteralKind.DOUBLE -> typed(e, RValue.DoubleV(e.text.trimEnd('d', 'D').toDoubleOrNull() ?: 0.0))
        LiteralKind.CHAR -> typed(e, RValue.CharV(e.value?.firstOrNull() ?: ' '))
        LiteralKind.STRING -> typed(e, RValue.StrV(e.value ?: "", interned = true))
        LiteralKind.BOOLEAN -> typed(e, RValue.BoolV(e.text == "true"))
        LiteralKind.NULL -> NULL
    }

    private fun typed(e: Expr, constant: RValue): JType {
        e.constant = constant
        return constant.jtype
    }

    private fun name(e: Expr.Name): JType {
        val symbol = lookup(e.name)
        if (symbol == null) {
            errors.add(Messages.unknownVariable(e.span, e.name, scopes.endedOn(e.name), Similar.to(e.name, scopes.visibleNames() + fieldNamesInScope())))
            return ERROR
        }
        if (symbol.isArrayParam) {
            unsupported(e.span, MAIN_ARGS)
            return ERROR
        }
        e.symbol = symbol
        useField(symbol, e.span, e.name)
        inheritedPrivate(symbol, e.span, e.name)
        requireValue(symbol, e.span)
        e.constant = symbol.constant
        return symbol.type
    }

    /**
     * A field named without an object in front of it (or with one): static code cannot use a field of an object, and a
     * static field of another class that a static starting value reads has to be set first.
     */
    private fun useField(symbol: VarSymbol, span: Span, name: String) {
        if (symbol.owner == null) return
        if (!symbol.isStatic && inStatic) errors.add(Messages.notStatic(span, name))
        val owner = symbol.owner
        if (symbol.isStatic && inStaticInitializer && owner != null && owner !== cur) cur.staticDependencies.add(owner)
    }

    /** A bare name that is a `private` field of a parent: the parent's code can use it, this class's cannot (E019). */
    private fun inheritedPrivate(symbol: VarSymbol, span: Span, name: String) {
        val owner = symbol.owner ?: return
        if (symbol.isPrivate && owner !== cur) errors.add(Messages.privateMember(span, name, owner.name))
    }

    /** A local variable or parameter, else a field of this class. A local hides a field of the same name (TC-D14). */
    private fun lookup(name: String): VarSymbol? = scopes.lookup(name)
        ?: cur.fields[name]?.takeIf { cur.allFieldsInScope || name in cur.fieldsInScope }
        // A field of a parent class, or a constant of an interface (J8b).
        ?: (cur.superclass?.findField(name) ?: cur.interfaces.firstNotNullOfOrNull { it.findField(name) })

    private fun fieldNamesInScope(): List<String> =
        cur.fields.keys.filter { cur.allFieldsInScope || it in cur.fieldsInScope } + cur.superclass?.allFieldNames.orEmpty() + cur.interfaces.flatMap { it.allFieldNames }

    /** Reading a variable that might have no value yet is E005. Said once per variable. A field always has one. */
    private fun requireValue(symbol: VarSymbol, span: Span) {
        if (symbol.owner != null || flow.has(symbol)) return
        errors.add(Messages.mightNotHaveValue(span, symbol.name))
        flow.assigned.add(symbol)
    }

    private fun unary(e: Expr.Unary): JType {
        val operand = e.operand
        val type = if (e.op == "-" && operand is Expr.Literal && (operand.kind == LiteralKind.INT || operand.kind == LiteralKind.LONG)) {
            literal(operand, negated = true).also { operand.jtype = it }
        } else {
            value(operand)
        }
        if (type == ERROR) return ERROR
        val ok = if (e.op == "~") type.prim.isIntegral else type.prim.isNumeric
        if (!ok) {
            errors.add(Messages.badOperand(e.span, e.op, type.display))
            return ERROR
        }
        e.constant = operand.constant?.let { Arith.unary(e.op, it) }
        return Types.unaryPromote(type.prim)
    }

    private fun incDec(e: Expr.IncDec): JType {
        if (inStaticInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val element = e.target as? Expr.Index
        if (element != null) {
            val type = index(element).also { element.jtype = it }
            if (type != ERROR && !type.prim.isNumeric) {
                errors.add(Messages.badOperand(e.span, e.op, type.display))
                return ERROR
            }
            return type
        }
        val symbol = targetVariable(e.target, e.op, e.span) ?: return ERROR
        requireValue(symbol, e.target.span)
        if (symbol.type == ERROR) return ERROR
        if (!symbol.type.prim.isNumeric) {
            errors.add(Messages.badOperand(e.span, e.op, symbol.type.display))
            return ERROR
        }
        if (symbol.isFinal) errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
        return symbol.type
    }

    /** The variable an assignment or `++` writes to, or null after reporting why there is none. */
    private fun targetVariable(target: Expr, op: String, span: Span): VarSymbol? {
        if (target !is Expr.Name) {
            val type = value(target)
            // `Main.count = 1;`, `c.count = 1;`, `this.label = label;`: a field.
            val field = (target as? Expr.Select)?.symbol
            if (field != null && type != ERROR) return field
            if (type == ERROR) return null
            // `a.length = 5` and `a.length++`: the length of an array is a final field.
            if (target is Expr.Select && target.isArrayLength) {
                errors.add(Messages.finalCannotChange(target.span, "length"))
            } else {
                errors.add(Messages.needsVariable(span, op))
            }
            return null
        }
        val symbol = lookup(target.name)
        if (symbol == null || symbol.isArrayParam) {
            target.jtype = name(target)
            return null
        }
        target.symbol = symbol
        symbol.reassigned = true
        target.jtype = symbol.type
        useField(symbol, target.span, target.name)
        inheritedPrivate(symbol, target.span, target.name)
        return symbol
    }

    /** Is [target] the field written as a bare name or as `this.name`? A constructor may give a `final` field its value only like that. */
    private fun isOwnField(target: Expr): Boolean = target is Expr.Name || (target is Expr.Select && target.target is Expr.This)

    private fun binary(e: Expr.Binary): JType {
        val left = value(e.left)
        val right = value(e.right)
        val type = binaryType(e.op, left, right, e.span)
        val l = e.left.constant
        val r = e.right.constant
        if (type != ERROR && l != null && r != null) {
            e.constant = when {
                type == STRING -> RValue.StrV(Format.text(l) + Format.text(r), interned = true)
                // Constant text is interned, so two constants are the same object when their text is equal.
                l is RValue.StrV && r is RValue.StrV -> RValue.BoolV((l.text == r.text) == (e.op == "=="))
                else -> try {
                    Arith.binary(e.op, l, r)
                } catch (zero: DivideByZero) {
                    null // not a constant: it fails when the program runs
                }
            }
        }
        return type
    }

    /** The result type of `left op right`, or ERROR after reporting E014. [shown] is the operator named in the message. */
    private fun binaryType(op: String, leftType: JType, rightType: JType, span: Span, shown: String = op): JType {
        if (leftType == ERROR || rightType == ERROR) return ERROR
        // A wrapper takes part in arithmetic as the primitive it holds.
        val left = leftType.prim
        val right = rightType.prim
        val bothNumeric = left.isNumeric && right.isNumeric
        val bothIntegral = left.isIntegral && right.isIntegral
        val bothBoolean = left == BOOLEAN && right == BOOLEAN
        val result = when (op) {
            "+" -> when {
                leftType == STRING || rightType == STRING -> STRING
                bothNumeric -> Types.promote(left, right)
                else -> null
            }
            "-", "*", "/", "%" -> if (bothNumeric) Types.promote(left, right) else null
            "<", "<=", ">", ">=" -> if (bothNumeric) BOOLEAN else null
            // Two wrappers (or a wrapper and null) are compared as objects; a wrapper and a primitive by value.
            "==", "!=" -> when {
                // Two kinds of object that can never be the same object (javac: incomparable types) cannot be compared;
                // an array only with the same kind of array, with null, or with an Object.
                leftType.isReference && rightType.isReference ->
                    if (Types.related(leftType, rightType)) BOOLEAN else null
                bothNumeric || bothBoolean -> BOOLEAN
                else -> null
            }
            "&", "|", "^" -> when {
                bothBoolean -> BOOLEAN
                bothIntegral -> Types.promote(left, right)
                else -> null
            }
            "<<", ">>", ">>>" -> if (bothIntegral) Types.unaryPromote(left) else null
            "&&", "||" -> if (bothBoolean) BOOLEAN else null
            else -> null
        }
        if (result == null) {
            errors.add(Messages.badOperands(span, shown, leftType.display, rightType.display))
            return ERROR
        }
        return result
    }

    private fun assign(e: Expr.Assign): JType {
        if (inStaticInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val element = e.target as? Expr.Index
        if (element != null) return assignElement(e, element)
        val symbol = targetVariable(e.target, e.op, e.span)
        if (symbol == null) {
            value(e.value)
            return ERROR
        }
        if (e.op == "=") {
            value(e.value)
            assignable(e.value, symbol.type)
            if (symbol.isFinal && symbol.owner != null && !symbol.isStatic) {
                // A `final` field of an object: only a constructor of its class may give it its value, once, and only if it has none yet.
                if (symbol.hasInitializer || !inConstructor || symbol.owner !== cur || !isOwnField(e.target)) {
                    errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
                } else {
                    constructorAssigned.add(symbol)
                }
            } else if (symbol.isFinal) {
                // A static field already has its value from its declaration.
                if (symbol.isStatic || (!flow.dead && symbol in flow.maybe)) {
                    errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
                } else {
                    finalWrites.add(FinalWrite(symbol, e.target.span))
                }
            }
            flow.assign(symbol)
            return symbol.type
        }
        requireValue(symbol, e.target.span)
        val value = value(e.value)
        if (symbol.isFinal) errors.add(Messages.finalCannotChange(e.target.span, symbol.name))
        compound(e, symbol.type, value)
        flow.assign(symbol)
        return symbol.type
    }

    /** `x += value` and friends: the operator must work on the two types, and the result must go back into the target. */
    private fun compound(e: Expr.Assign, targetType: JType, value: JType) {
        val op = e.op.dropLast(1)
        when {
            targetType == ERROR || value == ERROR -> {}
            targetType == STRING -> if (op != "+") errors.add(Messages.badOperands(e.span, e.op, STRING.display, value.display))
            // The result is cast back to the variable's type, and text cannot be cast to a number.
            value == STRING && op == "+" -> errors.add(Messages.wrongType(e.value.span, STRING.display, targetType.display))
            else -> {
                val result = binaryType(op, targetType, value, e.span, shown = e.op)
                // `Integer n; n += 1.5` would need a cast to Integer, which Java does not do by itself.
                if (targetType.isBox && result != ERROR && result != targetType.prim && result != BOOLEAN) {
                    errors.add(Messages.wrongType(e.value.span, result.display, targetType.display))
                }
            }
        }
    }

    /** `a[i] = value;` and `a[i] += value;` */
    private fun assignElement(e: Expr.Assign, target: Expr.Index): JType {
        val elementType = index(target).also { target.jtype = it }
        val value = value(e.value)
        if (e.op == "=") {
            if (elementType != ERROR) assignable(e.value, elementType)
        } else {
            compound(e, elementType, value)
        }
        return elementType
    }

    /** `array[index]`: the array must be an array, the index an `int`. */
    private fun index(e: Expr.Index): JType {
        val arrayType = value(e.array)
        value(e.index)
        requireInt(e.index)
        return when {
            arrayType == ERROR -> ERROR
            arrayType is JType.Arr -> arrayType.element
            else -> {
                errors.add(Messages.notAnArray(e.array.span, arrayType.display))
                ERROR
            }
        }
    }

    /** An array index or size is an `int`; a `char`, `short`, `byte` or `Integer` is turned into one, a `long` or `double` is not. */
    private fun requireInt(e: Expr) {
        val type = e.jtype
        when {
            type == ERROR -> {}
            type.prim == INT || type.prim == CHAR || type.prim == JType.BYTE || type.prim == JType.SHORT -> {}
            type.prim.isNumeric -> errors.add(Messages.needsCast(e.span, type.display, "int"))
            else -> errors.add(Messages.wrongType(e.span, type.display, "int"))
        }
    }

    /** `new int[3]`, `new int[2][3]`, `new int[]{1, 2}`: the sizes are `int`s and the list fits the element type. */
    private fun newArray(e: Expr.NewArray): JType {
        val element = resolveType(e.type)
        for (size in e.dims) {
            value(size)
            requireInt(size)
        }
        val type = withDims(element, e.dims.size + e.openDims)
        e.init?.let { arrayList(it, type) }
        return type
    }

    /** `new String("hi")`, `new StringBuilder()` (J7): the library class's constructors, picked by the argument types (rule 7.15). */
    private fun newObject(e: Expr.NewObject): JType {
        val cls = classNamed(e.name, e.nameSpan)
        if (cls != null) return newUserObject(e, cls)
        collectionName(e.name)?.let { return newCollection(e, it) }
        val types = e.args.map { value(it) }
        val candidates = Library.candidates(e.name, LibMethod.INIT, isStatic = true)
        if (candidates.isEmpty()) {
            if (e.name in JdkNames.classes || e.name in Features.MODELLED_CLASSES) {
                unsupported(e.span, "new ${e.name}(...)")
            } else {
                // `Thing t = new Thing();` names the missing class twice: once is enough.
                val said = errors.any { it.code == "E026" && it.span.startLine == e.nameSpan.startLine && it.message == "There is no type named ${e.name}." }
                if (!said) errors.add(Messages.unknownType(e.nameSpan, e.name, Similar.to(e.name, classes.keys + Types.WRITABLE.keys)))
            }
            return ERROR
        }
        if (types.any { it == ERROR }) return ERROR
        val method = Overloads.resolve(candidates, types)
        if (method == null) {
            errors.add(Messages.noSuchVersion(e.span, e.name, types.joinToString(", ") { it.display }, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        e.lib = method
        return method.returns
    }

    /** `new Counter("clicks")`: an object of a class of the program, made by the constructor that fits the arguments (rule 7.15). */
    private fun newUserObject(e: Expr.NewObject, cls: ClassInfo): JType {
        val types = e.args.map { value(it) }
        // Making an object takes steps (rule 4.5), which a starting value of a static field cannot have.
        if (inStaticInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        e.cls = cls
        if (cls.isAbstract) {
            errors.add(Messages.abstractNew(e.span, cls.name, cls.isInterface))
            return cls.type
        }
        if (types.any { it == ERROR }) return cls.type
        val given = types.joinToString(", ") { it.display }
        // A class with no constructor gets one from Java that takes nothing and does nothing.
        if (cls.constructors.isEmpty()) {
            if (types.isNotEmpty()) errors.add(Messages.noSuchVersion(e.span, cls.name, given, "${cls.name}()"))
            return cls.type
        }
        val ctor = Overloads.resolve(cls.constructors, types)
        if (ctor == null) {
            // An exception made with a cause is real Java that is not run yet.
            if (cls.isLibrary && types.any { it is JType.Obj && it.info.isThrowable }) {
                unsupported(e.span, "an exception made with a cause")
            } else {
                errors.add(Messages.noSuchVersion(e.span, cls.name, given, cls.constructors.joinToString(", ") { it.signature }))
            }
            return cls.type
        }
        checkAccess(ctor.decl.isPrivate, cls, e.span, ctor.signature)
        e.ctor = ctor.decl
        ctor.decl.thrown.forEach { thrownHere(it, e.span) }
        return cls.type
    }

    /** Reports E002 or E003 when the value of [e] cannot be stored in a variable of type [to]. */
    private fun assignable(e: Expr, to: JType): Boolean = fits(e.jtype, to, e.span, e.constant)

    /** The same for a value of type [from] that stands at [span]; [constant] is its value when it is known. */
    private fun fits(from: JType, to: JType, span: Span, constant: RValue?): Boolean {
        val ok = when {
            from == ERROR || to == ERROR -> return false
            from == to -> true
            // An array of objects used as an `Object[]` would let a store of the wrong kind through (ArrayStoreException): not run yet.
            to is JType.Arr && from is JType.Arr && to.element == JType.OBJECT && from.element.isReference -> {
                unsupported(span, "an array of ${from.element.display} used as an Object[]")
                return false
            }
            // An array of a child class used as an array of its parent would need ArrayStoreException: not run yet.
            to is JType.Arr && from is JType.Arr && to.element is JType.Obj && from.element is JType.Obj && Types.refAssignable(from.element, to.element) -> {
                unsupported(span, "an array of ${from.element.display} used as an ${to.display}")
                return false
            }
            to is JType.Arr -> from == NULL
            // A collection goes into a variable of its own kind or a kind it is, with the same arguments (J9a).
            to is JType.Coll -> from == NULL || (from is JType.Coll && Colls.assignable(from, to)) || (from is JType.Obj && Types.implementsJdk(from, to))
            to == STRING || to == JType.STRING_BUILDER -> from == NULL
            // Anything that is an object goes into an Object; a number or a truth value is boxed on the way.
            to == JType.OBJECT -> {
                if (from.isReference) {
                    true
                } else if (from.boxed != null) {
                    true
                } else {
                    unsupported(span, "a ${from.display} used as an Object")
                    return false
                }
            }
            to is JType.Obj -> {
                if (Types.refAssignable(from, to)) {
                    true
                } else if ((from is JType.Obj || from == JType.OBJECT) && Types.related(from, to)) {
                    // A parent's value where a child is wanted: it might be one, so javac asks for a cast.
                    errors.add(Messages.needsDowncast(span, from.display, to.display))
                    return false
                } else {
                    false
                }
            }
            // null goes into any wrapper; a primitive is boxed when it is exactly the wrapper's primitive.
            to.isBox -> from == NULL || from == to.unboxed || (to == JType.CHARACTER && Types.constantFits(constant, CHAR))
            from.isBox && to.isNumeric -> from.unboxed == to || Types.widens(from.unboxed!!, to)
            from.isBox && to == BOOLEAN -> from.unboxed == to
            from.isNumeric && to.isNumeric -> {
                if (Types.widens(from, to) || Types.constantFits(constant, to)) return true
                errors.add(Messages.needsCast(span, from.display, to.display))
                return false
            }
            else -> false
        }
        if (!ok) errors.add(Messages.wrongType(span, from.display, to.display))
        return ok
    }

    private fun conditional(e: Expr.Conditional): JType {
        val (whenTrue, whenFalse) = condition(e.condition)
        flow = whenTrue
        val a = value(e.whenTrue)
        val afterTrue = flow
        flow = whenFalse
        val b = value(e.whenFalse)
        flow = FlowState.join(afterTrue, flow)
        if (a == ERROR || b == ERROR) return ERROR
        val type = when {
            a == b -> a
            // A wrapper next to a primitive is unboxed first, as Java does.
            a.prim.isNumeric && b.prim.isNumeric -> when {
                a == CHAR && Types.constantFits(e.whenFalse.constant, CHAR) -> CHAR
                b == CHAR && Types.constantFits(e.whenTrue.constant, CHAR) -> CHAR
                else -> Types.promote(a.prim, b.prim)
            }
            a.prim == BOOLEAN && b.prim == BOOLEAN -> BOOLEAN
            a.isBox && b == NULL -> a
            b.isBox && a == NULL -> b
            a is JType.Arr && b == NULL -> a
            b is JType.Arr && a == NULL -> b
            a is JType.Obj && b == NULL -> a
            b is JType.Obj && a == NULL -> b
            a is JType.Obj && b is JType.Obj && b.info.isSubclassOf(a.info) -> a
            a is JType.Obj && b is JType.Obj && a.info.isSubclassOf(b.info) -> b
            (a == STRING || a == NULL) && (b == STRING || b == NULL) -> STRING
            else -> {
                // Java allows this by wrapping both values into objects, which arrives much later.
                unsupported(e.span, MIXED_CONDITIONAL)
                return ERROR
            }
        }
        val chosen = (e.condition.constant as? RValue.BoolV)?.let { if (it.v) e.whenTrue.constant else e.whenFalse.constant }
        e.constant = chosen?.let { Arith.cast(it, type) }
        return type
    }

    private fun cast(e: Expr.Cast): JType {
        val to = resolveType(e.type)
        val from = value(e.operand)
        if (to == ERROR || from == ERROR) return ERROR
        // A cast down to a collection would have to look at what the object is when it runs: not built.
        if (to is JType.Coll && (from !is JType.Coll || !Colls.assignable(from, to))) {
            unsupported(e.span, "a cast to a collection type")
            return ERROR
        }
        val ok = from == to || (from.isNumeric && to.isNumeric) || (to == STRING && from == NULL) ||
            (from.isBox && to.isNumeric && (from.unboxed == to || Types.widens(from.unboxed!!, to))) ||
            (to.isBox && (from == to.unboxed || from == NULL)) ||
            referenceCast(from, to)
        if (!ok) {
            errors.add(
                if (from.isReference && to.isReference) Messages.neverTheSame(e.operand.span, from.display, to.display)
                else Messages.wrongType(e.operand.span, from.display, to.display),
            )
            return ERROR
        }
        if (!to.isBox && (to.isNumeric || to == BOOLEAN || to == STRING)) e.constant = e.operand.constant?.let { Arith.cast(it, to) }
        return to
    }

    /**
     * A cast with an object type: up to a type that holds it, or down to what an `Object` (or, from J8b, a parent) may really
     * be, which is checked when the program runs. Two classes that can never meet are an error, as in javac. `(Object) 5`
     * boxes, and `(int) obj` unboxes an `Integer`.
     */
    private fun referenceCast(from: JType, to: JType): Boolean = when {
        to == JType.OBJECT && from.boxed != null -> true
        from == JType.OBJECT && to.boxed != null -> true
        from.isReference && to.isReference -> Types.related(from, to)
        else -> false
    }

    /** `value instanceof Type`: the value must be an object, and its type and the tested one must be able to meet. */
    private fun instanceOf(e: Expr.InstanceOf): JType {
        val from = value(e.operand)
        val to = resolveType(e.type)
        e.tested = to
        if (from == ERROR || to == ERROR) return BOOLEAN
        if (to is JType.Coll) {
            unsupported(e.type.span, "instanceof with a collection type")
            return BOOLEAN
        }
        when {
            !from.isReference -> errors.add(Messages.wrongType(e.operand.span, from.display, "an object"))
            !to.isReference -> errors.add(Messages.wrongType(e.type.span, to.display, "an object type"))
            !Types.related(from, to) -> errors.add(Messages.neverTheSame(e.operand.span, from.display, to.display))
        }
        return BOOLEAN
    }

    /** `this`: the object whose method or constructor is running. */
    private fun thisValue(e: Expr.This): JType {
        if (inStatic) errors.add(Messages.notStatic(e.span, "this"))
        return cur.type
    }

    /** `super.name` (a field of the parent, as the object sees it): its type is the parent class. `Shape.super` is only for calls. */
    private fun superValue(e: Expr.Super): JType {
        if (inStatic) errors.add(Messages.notStatic(e.span, "super"))
        e.from = cur.superclass
        if (e.qualifier != null) {
            errors.add(Messages.noSuchMember(e.span, e.qualifier, "field", "super", null))
            return ERROR
        }
        return cur.superclass?.type ?: JType.OBJECT
    }

    /** `target.name` used as a value: a static field (`Main.count`), the field of an object (`c.count`), a constant (`Integer.MAX_VALUE`) or `array.length`. */
    private fun select(e: Expr.Select): JType {
        val className = classNameOf(e.target)
        val cls = className?.let { classes[it] }
        when {
            cls != null -> return staticField(e, cls)
            className == "System" && e.name == "out" -> unsupported(e.span, SYSTEM_OUT_AS_VALUE)
            className != null -> {
                // `Integer.MAX_VALUE` and the like are constants of the program.
                val constant = Library.field(className, e.name)
                if (constant != null) {
                    e.constant = constant
                    return constant.jtype
                }
                staticMember(className, e.target.span, e.name, e.nameSpan, isCall = false)
            }
            else -> when (val type = value(e.target)) {
                ERROR -> {}
                is JType.Obj -> return objectField(e, type.info)
                is JType.Arr -> {
                    if (e.name == "length") {
                        e.isArrayLength = true
                        return INT
                    }
                    errors.add(Messages.noSuchMember(e.nameSpan, type.display, "field", e.name, Similar.to(e.name, listOf("length"))))
                }
                STRING -> {
                    // String has no fields; a method name without () is the usual slip.
                    val method = if ("String.${e.name}" in JdkNames.members) "${e.name}()" else null
                    errors.add(Messages.noSuchMember(e.nameSpan, STRING.display, "field", e.name, method ?: similarMember("String", e.name)))
                }
                else -> errors.add(Messages.noSuchMember(e.nameSpan, type.display, "field", e.name, null))
            }
        }
        return ERROR
    }

    /** `Counter.total`: a static field of a class of the program. */
    private fun staticField(e: Expr.Select, cls: ClassInfo): JType {
        val field = cls.findField(e.name)
        if (field == null) {
            errors.add(Messages.noSuchMember(e.nameSpan, cls.name, "field", e.name, Similar.to(e.name, cls.allFieldNames)))
            return ERROR
        }
        if (!field.isStatic) {
            errors.add(Messages.notStatic(e.nameSpan, e.name))
            return ERROR
        }
        checkAccess(field.isPrivate, field.owner ?: cls, e.nameSpan, e.name)
        e.symbol = field
        e.constant = field.constant
        useField(field, e.nameSpan, e.name)
        return field.type
    }

    /** `c.count`, `this.label`: a field of the object [e]'s target gives. */
    private fun objectField(e: Expr.Select, cls: ClassInfo): JType {
        val field = cls.findField(e.name)
        if (field == null) {
            // A method name without ( ) is the usual slip.
            val method = if (cls.visibleMethods(e.name).isNotEmpty()) "${e.name}()" else null
            errors.add(Messages.noSuchMember(e.nameSpan, cls.name, "field", e.name, method ?: Similar.to(e.name, cls.allFieldNames)))
            return ERROR
        }
        checkAccess(field.isPrivate, field.owner ?: cls, e.nameSpan, e.name)
        e.symbol = field
        return field.type
    }

    /** A `private` member can only be used by the code of its own class (E019). */
    private fun checkAccess(isPrivate: Boolean, owner: ClassInfo, span: Span, what: String) {
        if (isPrivate && owner !== cur) errors.add(Messages.privateMember(span, what, owner.name))
    }

    private fun call(e: Expr.Call): JType {
        val target = e.target
        if (target == null) return userCall(e, cur, Via.NAME)
        if (target is Expr.Super) return superCall(e, target)
        if (isSystemOut(target)) return printCall(e)
        val className = classNameOf(target)
        val cls = className?.let { classes[it] }
        if (cls != null) return userCall(e, cls, if (cls === cur) Via.OWN_CLASS else Via.CLASS)
        if (className != null) {
            val types = e.args.map { value(it) }
            if (needsImport(className, target)) return ERROR
            if (className in CollLib.staticOwners || (className == "Arrays" && e.name == "asList")) return collStatic(e, className, types)
            if (className in Library.staticOwners) return libCall(e, className, isStatic = true, types)
            staticMember(className, target.span, e.name, e.nameSpan, isCall = true)
            return ERROR
        }
        val type = value(target)
        if (type is JType.Obj) return userCall(e, type.info, Via.OBJECT)
        val types = e.args.map { value(it) }
        val owner = Library.ownerOf(type)
        when {
            type == ERROR -> {}
            type is JType.Coll -> return collCall(e, type, types)
            owner != null -> return libCall(e, owner, isStatic = false, types)
            type is JType.Arr -> arrayMethod(e, type)
            else -> errors.add(Messages.noSuchMember(e.nameSpan, type.display, "method", e.name, null))
        }
        return ERROR
    }

    /** How a call of a method of the program names it. */
    private enum class Via { NAME, OWN_CLASS, CLASS, OBJECT, SUPER }

    /**
     * `super.describe()` runs the parent's version of a method, `Shape.super.describe()` the default method of an interface the class
     * implements: the object's own class is not asked again (no dispatch).
     */
    private fun superCall(e: Expr.Call, target: Expr.Super): JType {
        if (inStatic) errors.add(Messages.notStatic(target.span, "super"))
        val qualifier = target.qualifier
        val from: ClassInfo?
        if (qualifier != null) {
            val named = classes[qualifier]
            if (named == null || !named.isInterface || named !in cur.interfaces) {
                e.args.forEach { value(it) }
                errors.add(
                    if (named == null) Messages.unknownType(target.span, qualifier, Similar.to(qualifier, classes.keys))
                    else Messages.noSuchMember(target.span, cur.name, "interface", qualifier, null),
                )
                return ERROR
            }
            from = named
        } else {
            from = cur.superclass
        }
        target.from = from
        if (from == null) {
            // The parent is Object: `super.toString()`, `super.equals(o)`, `super.hashCode()`.
            val types = e.args.map { value(it) }
            return libCall(e, "Object", isStatic = false, types)
        }
        return userCall(e, from, Via.SUPER)
    }

    /** A method called on an array: `a.length()` is a slip, the methods every object has are not supported yet. */
    private fun arrayMethod(e: Expr.Call, type: JType.Arr) {
        when {
            e.name == "length" -> errors.add(Messages.lengthIsNotAMethod(e.nameSpan, type.display))
            "Object.${e.name}" in JdkNames.members -> unsupported(e.nameSpan, "${type.display}.${e.name}()")
            else -> errors.add(Messages.noSuchMember(e.nameSpan, type.display, "method", e.name, null))
        }
    }

    /**
     * A JDK class that has to be imported (`Arrays`), named without its import. Reported as E029.
     * `java.util.Arrays.toString(a)`, written in full, needs none.
     */
    private fun needsImport(className: String, target: Expr): Boolean {
        val pkg = IMPORT_OF[className] ?: return false
        if (target is Expr.Select) return false
        val imported = unit.imports.any { import ->
            !import.isStatic && if (import.onDemand) import.name == pkg else import.name == "$pkg.$className"
        }
        if (imported) return false
        errors.add(Messages.needsImport(target.span, className, "$pkg.$className", noImportPlace))
        return true
    }

    /** The methods of [cls] called [name]: its own, and the ones every object has (`equals`, `hashCode`, `toString`) that it does not replace. */
    private fun candidatesOf(cls: ClassInfo, name: String): List<Overloadable> {
        val own = cls.visibleMethods(name)
        val inherited = Library.candidates("Object", name, isStatic = false).filter { lib -> own.none { it.params == lib.params } }
        // An exception also has `getMessage()` (J10).
        val exception = if (cls.isThrowable) Library.candidates("Throwable", name, isStatic = false).filter { lib -> own.none { it.params == lib.params } } else emptyList()
        return own + exception + inherited
    }

    /**
     * A call of a method of the program, as `add(1, 2)`, `Main.add(1, 2)`, `Dog.make("Rex")` or `c.increment()`: the overloads of
     * [cls] decide which one runs (rule 7.15). [via] says how the call names it.
     */
    private fun userCall(e: Expr.Call, cls: ClassInfo, via: Via): JType {
        val args = e.args.map { value(it) }
        if (inStaticInitializer) unsupported(e.span, FIELD_INITIALIZER_EFFECT)
        val candidates = candidatesOf(cls, e.name)
        if (candidates.isEmpty()) {
            when {
                cls.isThrowable && "Throwable.${e.name}" in JdkNames.members -> unsupported(e.nameSpan, "Throwable.${e.name}()")
                "Object.${e.name}" in JdkNames.members -> unsupported(e.nameSpan, "Object.${e.name}()")
                via == Via.NAME || via == Via.OWN_CLASS -> errors.add(Messages.unknownMethod(e.nameSpan, e.name, Similar.to(e.name, cls.allMethodNames)))
                else -> errors.add(Messages.noSuchMember(e.nameSpan, cls.name, "method", e.name, Similar.to(e.name, cls.allMethodNames)))
            }
            return ERROR
        }
        if (args.any { it == ERROR }) return ERROR
        val method = Overloads.resolve(candidates, args)
        if (method == null) {
            // An array of children where an array of the parent is asked for is fine in Java but not run yet.
            val covariant = candidates.firstOrNull { c ->
                c.params.size == args.size && c.params.indices.any { i ->
                    val a = args[i]
                    val p = c.params[i]
                    a is JType.Arr && p is JType.Arr && a.element is JType.Obj && p.element is JType.Obj && Types.refAssignable(a.element, p.element)
                }
            }
            if (covariant != null) {
                val i = covariant.params.indices.first { covariant.params[it] is JType.Arr && args[it] is JType.Arr && (args[it] as JType.Arr).element is JType.Obj && (covariant.params[it] as JType.Arr).element is JType.Obj && Types.refAssignable((args[it] as JType.Arr).element, (covariant.params[it] as JType.Arr).element) }
                unsupported(e.span, "an array of ${(args[i] as JType.Arr).element.display} used as an ${covariant.params[i].display}")
                return ERROR
            }
            val given = args.joinToString(", ") { it.display }
            val signatures = candidates.joinToString(", ") { (it as? MethodSym)?.signature ?: (it as LibMethod).signature }
            errors.add(Messages.noSuchVersion(e.span, e.name, given, signatures))
            return ERROR
        }
        // An instance method needs an object: a bare name in static code, or a class name in front, has none.
        val needsObject = (via == Via.NAME && inStatic) || via == Via.CLASS || via == Via.OWN_CLASS
        return when (method) {
            is MethodSym -> {
                checkAccess(method.decl.isPrivate, method.decl.owner ?: cls, e.nameSpan, method.signature)
                if (!method.isStatic && needsObject) errors.add(Messages.notStatic(e.nameSpan, e.name))
                if (via == Via.SUPER && !method.decl.hasBody) {
                    errors.add(Messages.abstractViaSuper(e.nameSpan, method.signature, method.decl.owner?.name ?: cls.name))
                }
                e.method = method.decl
                method.decl.thrown.forEach { thrownHere(it, e.span) }
                method.decl.returns
            }
            is LibMethod -> {
                if (needsObject) errors.add(Messages.notStatic(e.nameSpan, e.name))
                e.lib = method
                method.returns
            }
            else -> ERROR
        }
    }

    /** A call of a built-in method: `Math.max(a, b)`, `Integer.parseInt(s)`, `s.length()`. */
    private fun libCall(e: Expr.Call, owner: String, isStatic: Boolean, args: List<JType>): JType {
        val candidates = Library.candidates(owner, e.name, isStatic)
        if (candidates.isEmpty()) {
            // A real member the interpreter lacks is UNSUPPORTED; one the JDK lacks too is a typo.
            val similar = similarMember(owner, e.name)
            if ("$owner.${e.name}" in JdkNames.members) unsupported(e.nameSpan, "$owner.${e.name}()")
            else errors.add(Messages.noSuchMember(e.nameSpan, owner, "method", e.name, similar))
            return ERROR
        }
        if (args.any { it == ERROR }) return ERROR
        val method = resolveLib(candidates, args)
        if (method == null) {
            val given = args.joinToString(", ") { it.display }
            errors.add(Messages.noSuchVersion(e.span, e.name, given, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        e.lib = method
        return method.returnOf?.invoke(args) ?: method.returns
    }

    /** The method a call runs: by the rules of overloading, or, for a method that takes any number of extra arguments, by its fixed ones and each extra one. */
    private fun resolveLib(candidates: List<LibMethod>, args: List<JType>): LibMethod? {
        val variadic = candidates.singleOrNull()?.takeIf { it.variadic != null } ?: return Overloads.resolve(candidates, args)
        val fixed = variadic.params.size
        if (args.size < fixed) return null
        val extra = variadic.variadic!!
        val fixedOk = (0 until fixed).all { Overloads.fits(args[it], variadic.params[it], loose = true) }
        val rest = args.drop(fixed)
        // One array of the extra kind stands for all of them: `String.join(",", words)`.
        val single = rest.singleOrNull()
        val arrayGiven = single is JType.Arr && !(single.element.isNumeric || single.element == JType.BOOLEAN)
        val extraOk = arrayGiven || rest.all { Overloads.fits(it, extra, loose = true) }
        return if (fixedOk && extraOk) variadic else null
    }

    /** `System.out.printf("%d", n)`: a format, then any values. Prints without a newline of its own (J7). */
    private fun printfCall(e: Expr.Call): JType {
        val types = e.args.map { value(it) }
        if (types.any { it == ERROR }) return ERROR
        val extrasOk = types.drop(1).all { Overloads.fits(it, JType.OBJECT, loose = true) || it is JType.Arr }
        if (types.isEmpty() || (types[0] != STRING && types[0] != NULL) || !extrasOk) {
            errors.add(Messages.noSuchVersion(e.span, e.name, types.joinToString(", ") { it.display }, "${e.name}(String, Object...)"))
            return ERROR
        }
        e.builtin = Builtin.PRINTF
        return VOID
    }

    private fun printCall(e: Expr.Call): JType {
        if (e.name == "printf" || e.name == "format") return printfCall(e)
        val newline = e.name == "println"
        if (e.name != "print" && !newline) {
            e.args.forEach { value(it) }
            if ("PrintStream.${e.name}" in JdkNames.members) {
                unsupported(e.nameSpan, "PrintStream.${e.name}()")
            } else {
                errors.add(Messages.noSuchMember(e.nameSpan, "System.out", "method", e.name, Similar.to(e.name, PRINT_METHODS)))
            }
            return ERROR
        }
        val types = e.args.map { value(it) }
        val countOk = if (newline) types.size <= 1 else types.size == 1
        if (!countOk || NULL in types) {
            val available = if (newline) "println(), println(value)" else "print(value)"
            errors.add(Messages.noSuchVersion(e.span, e.name, types.joinToString(", ") { it.display }, available))
            return ERROR
        }
        e.builtin = if (newline) Builtin.PRINTLN else Builtin.PRINT
        return VOID
    }

    private fun isSystemOut(target: Expr): Boolean =
        target is Expr.Select && target.name == "out" && classNameOf(target.target) == "System"

    /** A capitalized name that is not a variable stands for a class. */
    private fun classNameOf(target: Expr): String? = when {
        target is Expr.Name && target.name[0].isUpperCase() && lookup(target.name) == null -> target.name
        // `java.util.Arrays`, written in full.
        target is Expr.Select && target.name[0].isUpperCase() && isPackage(target.target) -> target.name
        else -> null
    }

    /** `java`, `java.util`: a name that starts with `java` (which is no variable) and goes on with lower-case names. */
    private fun isPackage(e: Expr): Boolean = when (e) {
        is Expr.Name -> e.name == "java" && lookup("java") == null
        is Expr.Select -> e.name[0].isLowerCase() && isPackage(e.target)
        else -> false
    }

    /** `Type.member`, where Type is not a variable. */
    private fun staticMember(className: String, classSpan: Span, member: String, memberSpan: Span, isCall: Boolean) {
        if (className in Features.MODELLED_CLASSES) {
            jdkMember(className, className, member, memberSpan, isCall)
        } else if (className in JdkNames.classes) {
            unsupported(classSpan, "class $className")
        } else {
            errors.add(Messages.unknownType(classSpan, className, Similar.to(className, KNOWN_CLASSES)))
        }
    }

    /**
     * A member of a modelled JDK class that level J1a does not have. A real one is named as
     * unsupported; one the JDK does not have either is a typo.
     */
    private fun jdkMember(jdkType: String, shown: String, member: String, span: Span, isCall: Boolean) {
        if ("$jdkType.$member" in JdkNames.members) {
            unsupported(span, "$jdkType.$member" + if (isCall) "()" else "")
        } else {
            errors.add(Messages.noSuchMember(span, shown, if (isCall) "method" else "field", member, similarMember(jdkType, member)))
        }
    }

    private fun similarMember(jdkType: String, member: String): String? {
        val prefix = "$jdkType."
        return Similar.to(member, JdkNames.members.filter { it.startsWith(prefix) }.map { it.substring(prefix.length) }.sorted())
    }

    /** The type a learner wrote, or ERROR after reporting what is wrong with it. */
    private fun resolveType(node: TypeNode): JType = withDims(resolveElementType(node), node.dims)

    /** The type a learner wrote without its `[]` pairs. */
    private fun resolveElementType(node: TypeNode): JType {
        classNamed(node.name, node.span)?.let { return it.type }
        Types.WRITABLE[node.name]?.let { return it }
        collectionType(node)?.let { return it }
        val simple = node.name.substringAfterLast('.')
        when {
            node.name in JavaWords.PRIMITIVE_TYPES -> unsupported(node.span, node.name)
            simple in Features.MODELLED_CLASSES || simple in JdkNames.classes -> unsupported(node.span, "class $simple")
            else -> errors.add(Messages.unknownType(node.span, node.name, Similar.to(node.name, classes.keys + unit.libraryClasses.keys + Types.WRITABLE.keys)))
        }
        return ERROR
    }

    // ---- Collections (J9a) ----

    /** The collection class a written name means (`List`, `java.util.List`, `Map.Entry`, `Entry` when imported), or null. */
    private fun collectionName(raw: String): String? {
        val name = raw.removePrefix("java.util.")
        if (name == "Entry") return if (importedFrom("java.util.Map", "Entry")) "Map.Entry" else null
        return name.takeIf { it in Colls.ARITY }
    }

    /** `import java.util.Map.Entry;` or `import java.util.Map.*;` (or, for [pkg] = `java.util`, `import java.util.*;`). */
    private fun importedFrom(pkg: String, simple: String): Boolean =
        unit.imports.any { import -> !import.isStatic && if (import.onDemand) import.name == pkg else import.name == "$pkg.$simple" }

    /** A JDK collection class named without its import: E029, as for `Arrays`. `Map.Entry` needs `Map`. */
    private fun requireTypeImport(name: String, span: Span) {
        val simple = name.substringBefore('.')
        if (simple == "Map" && name == "Map.Entry" && importedFrom("java.util.Map", "Entry")) return
        if (importedFrom("java.util", simple)) return
        errors.add(Messages.needsImport(span, simple, "java.util.$simple", noImportPlace))
    }

    /** `List<Integer>`, `Map<String, List<Integer>>`: the written type with its type arguments, or null when the name is no collection. */
    private fun collectionType(node: TypeNode): JType? {
        val name = collectionName(node.name) ?: return null
        if (!node.name.startsWith("java.util.")) requireTypeImport(name, node.span)
        if (node.diamond) {
            errors.add(Messages.diamondOutsideNew(node.span))
            return ERROR
        }
        if (!node.hasArgs) {
            unsupported(node.span, RAW_TYPE)
            return ERROR
        }
        val arity = Colls.ARITY.getValue(name)
        if (node.args.size != arity) {
            errors.add(Messages.wrongTypeArgumentCount(node.span, name, arity, node.args.size))
            return ERROR
        }
        return collectionOf(name, node.args.map { typeArgument(it) }, node.span)
    }

    /** The collection type of class [name] with [args] (already resolved); ERROR when an argument is. */
    private fun collectionOf(name: String, args: List<JType>, span: Span, diamond: Boolean = false): JType {
        if (args.any { it == ERROR }) return ERROR
        return JType.Coll(name, args, diamond)
    }

    /** One type between the brackets: an object type, not a primitive and not `?`. */
    private fun typeArgument(arg: TypeNode): JType {
        if (arg.name == "?") {
            unsupported(arg.span, "wildcard types (<?>)")
            return ERROR
        }
        val type = resolveType(arg)
        if (type == ERROR) return ERROR
        if (type.isNumeric || type == BOOLEAN) {
            errors.add(Messages.primitiveTypeArgument(arg.span, type.display, type.boxed?.display ?: "the wrapper class of ${type.display}"))
            return ERROR
        }
        return type
    }

    /** `new ArrayList<>()`, `new HashMap<String, Integer>()`: a collection made by the library. */
    private fun newCollection(e: Expr.NewObject, name: String): JType {
        if (!e.name.startsWith("java.util.")) requireTypeImport(name, e.nameSpan)
        val types = e.args.map { value(it) }
        if (name !in Colls.CONCRETE) {
            errors.add(Messages.abstractNew(e.span, name, isInterface = true))
            return ERROR
        }
        if (!e.diamond && e.typeArgs.isEmpty()) {
            unsupported(e.span, RAW_TYPE)
            return ERROR
        }
        val arity = Colls.ARITY.getValue(name)
        val given = types.firstOrNull() as? JType.Coll
        val type: JType = if (e.diamond) {
            // The arguments are the target's: what is built here goes into a variable of a type that says them. A collection that
            // is copied says its own, for the case that nothing says more (`new ArrayList<>(list).get(0)`).
            val args = given?.args?.takeIf { it.size == arity && !given.diamond } ?: List(arity) { JType.OBJECT }
            JType.Coll(name, args, diamond = true)
        } else {
            if (e.typeArgs.size != arity) {
                errors.add(Messages.wrongTypeArgumentCount(e.span, name, arity, e.typeArgs.size))
                return ERROR
            }
            collectionOf(name, e.typeArgs.map { typeArgument(it) }, e.span)
        }
        if (type == ERROR || types.any { it == ERROR }) return ERROR
        val recv = type as JType.Coll
        val candidates = CollLib.constructors(recv)
        val method = Overloads.resolve(candidates, types)
        if (method == null) {
            errors.add(Messages.noSuchVersion(e.span, name, types.joinToString(", ") { it.display }, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        e.lib = method
        return recv
    }

    /** A method called on a collection: `list.add(5)`, `map.get("a")`, `it.next()`. */
    private fun collCall(e: Expr.Call, recv: JType.Coll, args: List<JType>): JType {
        val candidates = CollLib.candidates(recv, e.name)
        if (candidates.isEmpty()) {
            if ("${recv.name}.${e.name}" in JdkNames.members) unsupported(e.nameSpan, "${recv.name}.${e.name}()")
            else errors.add(Messages.noSuchMember(e.nameSpan, recv.display, "method", e.name, Similar.to(e.name, CollLib.names(recv))))
            return ERROR
        }
        if (args.any { it == ERROR }) return ERROR
        val method = Overloads.resolve(candidates, args)
        if (method == null) {
            errors.add(Messages.noSuchVersion(e.span, e.name, args.joinToString(", ") { it.display }, candidates.joinToString(", ") { it.signature }))
            return ERROR
        }
        e.lib = method
        return method.returns
    }

    /** `List.of(...)`, `Arrays.asList(...)` and `Collections.sort(...)` and its kin. */
    private fun collStatic(e: Expr.Call, className: String, args: List<JType>): JType {
        if (args.any { it == ERROR }) return ERROR
        fun elementOf(types: List<JType>): JType? {
            val boxed = types.filter { it != NULL }.map { it.boxed ?: it }
            val first = boxed.distinct()
            return when {
                first.isEmpty() -> OBJECT_ELEMENT
                first.size == 1 -> first[0]
                else -> first.firstOrNull { head -> boxed.all { Overloads.fits(it, head, loose = true) } }
            }
        }
        when {
            className == "List" && e.name == "of" || className == "Arrays" && e.name == "asList" -> {
                val readOnly = className == "List"
                // One array of objects stands for its values (`List.of(words)`, `Arrays.asList(words)`); an array of numbers is one value.
                val single = args.singleOrNull() as? JType.Arr
                if (single != null && (single.element.isReference)) {
                    e.lib = CollLib.listOfArray(single.element, readOnly)
                    return JType.Coll("List", listOf(single.element))
                }
                if (args.isEmpty()) {
                    e.lib = CollLib.listOfValues(className, e.name, JType.OBJECT, 0, readOnly)
                    return JType.Coll("List", emptyList(), diamond = true)
                }
                val element = elementOf(args)
                if (element == null || element == OBJECT_ELEMENT) {
                    unsupported(e.span, "${className}.${e.name} with values of different kinds")
                    return ERROR
                }
                e.lib = CollLib.listOfValues(className, e.name, element, args.size, readOnly)
                return JType.Coll("List", listOf(element))
            }
            className == "Collections" -> {
                val list = args.firstOrNull() as? JType.Coll
                if (e.name !in COLLECTIONS_METHODS) {
                    staticMember(className, e.span, e.name, e.nameSpan, isCall = true)
                    return ERROR
                }
                if (list == null || !Colls.isKindOf(list.name, if (e.name == "max" || e.name == "min") "Collection" else "List")) {
                    val shown = when (e.name) {
                        "sort", "reverse" -> "${e.name}(List)"
                        "swap" -> "swap(List, int, int)"
                        else -> "${e.name}(Collection)"
                    }
                    errors.add(Messages.noSuchVersion(e.span, e.name, args.joinToString(", ") { it.display }, shown))
                    return ERROR
                }
                val element = list.args.getOrElse(0) { JType.OBJECT }
                val withComparator = args.size == 2 && e.name in ORDERED
                if (withComparator) {
                    // `Collections.sort(list, new ByName())`: the second value must be a `Comparator` of the list's values (or of a parent of them).
                    val given = args[1]
                    val wanted = JType.Coll("Comparator", listOf(element))
                    if (given != NULL && !Overloads.fits(given, wanted, loose = false)) {
                        val shown = if (e.name == "sort") "sort(List<${element.display}>, Comparator<${element.display}>)" else "${e.name}(Collection<${element.display}>, Comparator<${element.display}>)"
                        errors.add(Messages.noSuchVersion(e.span, e.name, args.joinToString(", ") { it.display }, shown))
                        return ERROR
                    }
                } else if (e.name in ORDERED && !CollLib.isNaturallyOrdered(element)) {
                    // Without a `Comparator` the values need an order of their own: numbers, text, or a class that implements `Comparable`.
                    errors.add(Messages.notComparable(e.args[0].span, list.display, element.display))
                    return ERROR
                }
                val method = CollLib.collectionsMethod(e.name, list, withComparator)!!
                if (Overloads.resolve(listOf(method), args) == null) {
                    errors.add(Messages.noSuchVersion(e.span, e.name, args.joinToString(", ") { it.display }, method.signature))
                    return ERROR
                }
                e.lib = method
                return method.returns
            }
        }
        // `List.copyOf` and the rest of `List`: real, but not built.
        if ("$className.${e.name}" in JdkNames.members) unsupported(e.nameSpan, "$className.${e.name}()")
        else errors.add(Messages.noSuchMember(e.nameSpan, className, "method", e.name, similarMember(className, e.name)))
        return ERROR
    }

    private fun unsupported(span: Span, feature: String) {
        unsupported.add(Messages.unsupported(span, feature))
    }

    private fun strip(e: Expr): Expr {
        var core = e
        while (core is Expr.Paren) core = core.inner
        return core
    }

    companion object {
        const val MAX_ERRORS = 10
        const val MAX_UNSUPPORTED = 5

        /** Valid Java that the checker, not the feature scan, has to turn away. */
        const val MIXED_CONDITIONAL = "?: with two different kinds of value"
        const val SYSTEM_OUT_AS_VALUE = "System.out used as a value"
        const val LABEL_NOT_ON_LOOP = "labels on statements that are not loops"
        const val MAIN_ARGS = "the args parameter of main"
        /** The public methods of `Object` that a class may replace, by name, with the parameter types of each. */
        val OBJECT_METHODS: Map<String, List<List<JType>>> = mapOf(
            "toString" to listOf(emptyList()),
            "hashCode" to listOf(emptyList()),
            "equals" to listOf(listOf(JType.OBJECT)),
        )

        /** The methods an exception class may replace (J10). */
        private val THROWABLE_METHODS = setOf("getMessage", "getLocalizedMessage")

        const val RAW_TYPE = "a collection without <...> (a raw type)"
        /** The JDK interfaces a class of the program may implement (J9b). */
        private val JDK_INTERFACES = setOf("Comparable", "Comparator")
        private val OBJECT_ELEMENT: JType = JType.CLASS_PLACEHOLDER
        private val COLLECTIONS_METHODS = setOf("sort", "reverse", "max", "min", "swap")
        private val ORDERED = setOf("sort", "max", "min")

        const val FIELD_INITIALIZER_EFFECT = "a call or an assignment in the initializer of a static field"

        /** The JDK classes a program has to import, and the package each is in. */
        private val IMPORT_OF = mapOf("Arrays" to "java.util", "List" to "java.util", "Collections" to "java.util")

        private const val MAIN_SIGNATURE = "public static void main(String[] args)"
        private val PRINT_METHODS = listOf("print", "println", "printf")
        private val KNOWN_CLASSES = listOf("String", "System", "Math", "Integer", "Long", "Double", "Boolean", "Character")
    }
}
