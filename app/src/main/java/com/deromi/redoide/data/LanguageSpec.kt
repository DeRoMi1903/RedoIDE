package com.deromi.redoide.data

enum class LanguageSpec(
    val displayName: String,
    val extension: String,
    val runCommandHint: String,
    val keywords: Set<String>,
    val lineComment: String,
    val starterCode: String
) {
    PYTHON(
        displayName = "Python",
        extension = "py",
        runCommandHint = "python3",
        keywords = setOf(
            "def", "class", "import", "from", "as", "if", "elif", "else",
            "for", "while", "break", "continue", "return", "yield", "try",
            "except", "finally", "raise", "with", "lambda", "pass", "in",
            "is", "not", "and", "or", "True", "False", "None", "async", "await"
        ),
        lineComment = "#",
        starterCode = """# RedoIDE Python 3 Workspace
import math

def greet(name: str) -> str:
    return f"Привет, {name}! Добро пожаловать в RedoIDE."

if __name__ == "__main__":
    print(greet("Разработчик"))
    numbers = [x ** 2 for x in range(1, 6)]
    print("Квадраты:", numbers)
"""
    ),
    CSHARP(
        displayName = "C#",
        extension = "cs",
        runCommandHint = "dotnet run",
        keywords = setOf(
            "using", "namespace", "class", "struct", "interface", "enum",
            "public", "private", "protected", "internal", "static", "void",
            "int", "string", "bool", "double", "float", "var", "new",
            "return", "if", "else", "for", "foreach", "while", "switch",
            "case", "break", "try", "catch", "finally", "async", "await", "true", "false", "null"
        ),
        lineComment = "//",
        starterCode = """using System;
using System.Linq;

namespace RedoIDEApp
{
    class Program
    {
        static void Main(string[] args)
        {
            Console.WriteLine("Привет из C# в RedoIDE!");
            var squares = Enumerable.Range(1, 5).Select(x => x * x);
            Console.WriteLine("Квадраты: " + string.Join(", ", squares));
        }
    }
}
"""
    ),
    KOTLIN(
        displayName = "Kotlin",
        extension = "kt",
        runCommandHint = "kotlinc",
        keywords = setOf(
            "package", "import", "fun", "val", "var", "class", "object",
            "interface", "data", "sealed", "enum", "if", "else", "when",
            "for", "while", "return", "try", "catch", "finally", "true",
            "false", "null", "override", "private", "public", "suspend"
        ),
        lineComment = "//",
        starterCode = """fun main() {
    println("Привет из Kotlin в RedoIDE!")
    val items = (1..5).map { it * it }
    println("Квадраты: ${'$'}items")
}
"""
    ),
    JAVASCRIPT(
        displayName = "JavaScript",
        extension = "js",
        runCommandHint = "node",
        keywords = setOf(
            "const", "let", "var", "function", "return", "if", "else",
            "for", "while", "switch", "case", "break", "try", "catch",
            "finally", "class", "extends", "import", "export", "async",
            "await", "true", "false", "null", "undefined", "new"
        ),
        lineComment = "//",
        starterCode = """// RedoIDE JavaScript
const greet = (name) => `Привет, ${'$'}{name}!`;
console.log(greet("RedoIDE"));
console.log([1, 2, 3, 4, 5].map(x => x * x));
"""
    ),
    CPP(
        displayName = "C++",
        extension = "cpp",
        runCommandHint = "g++",
        keywords = setOf(
            "include", "using", "namespace", "int", "double", "float", "char",
            "bool", "void", "auto", "const", "class", "struct", "public",
            "private", "return", "if", "else", "for", "while", "switch",
            "case", "break", "true", "false", "nullptr", "std"
        ),
        lineComment = "//",
        starterCode = """#include <iostream>
#include <vector>

int main() {
    std::cout << "Привет из C++ в RedoIDE!" << std::endl;
    return 0;
}
"""
    ),
    JAVA(
        displayName = "Java",
        extension = "java",
        runCommandHint = "java",
        keywords = setOf(
            "package", "import", "public", "private", "protected", "class",
            "interface", "static", "void", "int", "String", "boolean",
            "double", "new", "return", "if", "else", "for", "while",
            "try", "catch", "finally", "true", "false", "null"
        ),
        lineComment = "//",
        starterCode = """public class Main {
    public static void main(String[] args) {
        System.out.println("Привет из Java в RedoIDE!");
    }
}
"""
    );

    companion object {
        fun fromFileName(fileName: String): LanguageSpec {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == ext } ?: PYTHON
        }
    }
}
