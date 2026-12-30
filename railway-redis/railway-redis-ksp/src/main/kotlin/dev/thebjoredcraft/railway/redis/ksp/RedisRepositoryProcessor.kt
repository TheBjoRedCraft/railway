package dev.thebjoredcraft.railway.redis.ksp

import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*
import com.google.devtools.ksp.validate
import java.io.OutputStreamWriter

class RedisRepositoryProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val (valid, invalid) = resolver
            .getSymbolsWithAnnotation("$ANNOTATION_PACKAGE.RedisRepository")
            .partition { it.validate() }

        for (symbol in valid.filterIsInstance<KSClassDeclaration>()) {
            if (symbol.classKind != ClassKind.INTERFACE || symbol.parentDeclaration != null) {
                logger.error("@RedisRepository is only supported on top level interfaces", symbol)
                continue
            }

            generateRepositoryImpl(symbol)
        }

        return invalid
    }

    private fun generateRepositoryImpl(classDecl: KSClassDeclaration) {
        val packageName = classDecl.packageName.asString()
        val interfaceName = classDecl.simpleName.asString()
        val implName = "${interfaceName}Impl"
        val repoPrefix = classDecl.findAnnotation { it == "RedisRepository" }!!.firstArgument()

        val functions = classDecl.getDeclaredFunctions()
            .filter { it.isAbstract }
            .mapNotNull { generateFunction(it, repoPrefix) }
            .toList()

        val file = codeGenerator.createNewFile(
            Dependencies(false, classDecl.containingFile!!),
            packageName,
            implName
        )

        OutputStreamWriter(file, Charsets.UTF_8).use { writer ->
            if (packageName.isNotEmpty()) {
                writer.write("package $packageName\n\n")
            }

            writer.write("import dev.thebjoredcraft.railway.redis.runtime.*\n")
            writer.write("import dev.thebjoredcraft.railway.redis.serialization.*\n")
            writer.write("import org.redisson.api.RedissonReactiveClient\n\n")

            writer.write("internal class $implName(\n")
            writer.write("    private val client: RedissonReactiveClient\n")
            writer.write(") : $interfaceName {\n")
            writer.write(functions.joinToString("\n"))
            writer.write("}\n")
        }
    }

    private fun generateFunction(func: KSFunctionDeclaration, repoPrefix: String): String? {
        val annotation = func.findAnnotation { it in STRUCTURES }

        if (annotation == null) {
            logger.error("Missing redis key annotation, e.g. @RedisBucketKey", func)
            return null
        }

        val structure = STRUCTURES.getValue(annotation.shortName.asString())
        val returnType = func.returnType!!.resolve()

        if (returnType.declaration.qualifiedName?.asString() != "$API_PACKAGE.${structure.type}") {
            logger.error("@${annotation.shortName.asString()} requires the return type ${structure.type}", func)
            return null
        }

        val key = resolveKey(func, repoPrefix, annotation.firstArgument()) ?: return null
        val parameters = func.parameters.joinToString(", ") {
            "${it.name!!.asString()}: ${it.type.resolve().toTypeName()}"
        }
        val typeArguments = returnType.toTypeArguments()

        return """
            |    override fun ${func.simpleName.asString()}($parameters): ${returnType.toTypeName()} =
            |        Internal${structure.type}(client.${structure.getter}("$key", ${structure.codec}$typeArguments()))
            |""".trimMargin()
    }

    private fun resolveKey(func: KSFunctionDeclaration, repoPrefix: String, template: String): String? {
        val parameters = func.parameters.map { it.name!!.asString() }
        val key = if (repoPrefix.isNotEmpty()) "$repoPrefix:$template" else template
        val unknown = PLACEHOLDER.findAll(key).map { it.groupValues[1] }.filter { it !in parameters }.toList()

        if (unknown.isNotEmpty()) {
            logger.error("Unknown placeholders in redis key: ${unknown.joinToString()}", func)
            return null
        }

        return key
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace(PLACEHOLDER) { "\${${it.groupValues[1]}}" }
    }

    private fun KSClassDeclaration.getDeclaredFunctions() =
        declarations.filterIsInstance<KSFunctionDeclaration>()

    private fun KSAnnotated.findAnnotation(predicate: (String) -> Boolean) = annotations.firstOrNull {
        predicate(it.shortName.asString()) &&
                it.annotationType.resolve().declaration.packageName.asString() == ANNOTATION_PACKAGE
    }

    private fun KSAnnotation.firstArgument() = arguments.first().value.toString()

    private fun KSType.toTypeName(): String {
        val name = declaration.qualifiedName?.asString() ?: "Any"
        return name + toTypeArguments() + if (isMarkedNullable) "?" else ""
    }

    private fun KSType.toTypeArguments(): String {
        if (arguments.isEmpty()) return ""

        return arguments.joinToString(", ", "<", ">") {
            val type = it.type?.resolve()?.toTypeName()

            when {
                type == null || it.variance == Variance.STAR -> "*"
                it.variance == Variance.INVARIANT -> type
                else -> "${it.variance.label} $type"
            }
        }
    }

    private data class Structure(val type: String, val getter: String, val codec: String = "railwayCodec")

    private companion object {
        const val ANNOTATION_PACKAGE = "dev.thebjoredcraft.railway.redis.annotations"
        const val API_PACKAGE = "dev.thebjoredcraft.railway.redis.api"

        val PLACEHOLDER = Regex("\\{(\\w+)}")
        val STRUCTURES = mapOf(
            "RedisBucketKey" to Structure("RedisValue", "getBucket"),
            "RedisDequeKey" to Structure("RedisDeque", "getDeque"),
            "RedisMapKey" to Structure("RedisMap", "getMap", "railwayMapCodec"),
            "RedisQueueKey" to Structure("RedisQueue", "getQueue"),
            "RedisSetKey" to Structure("RedisSet", "getSet"),
            "RedisSortedSetKey" to Structure("RedisSortedSet", "getScoredSortedSet"),
            "RedisStreamKey" to Structure("RedisStream", "getStream", "railwayStreamCodec")
        )
    }
}

class RedisRepositoryProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor {
        return RedisRepositoryProcessor(environment.codeGenerator, environment.logger)
    }
}
