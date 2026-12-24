package com.zerocore.linux.data

data class CodeLanguage(
    val id: String,
    val name: String,
    val extension: String,
    val runCommand: String,
    val checkBinary: String,
    val apkPackage: String,
    val aptPackage: String,
    val template: String,
    val isWebPreview: Boolean = false
)

object CodeLanguageCatalog {
    val all: List<CodeLanguage> = listOf(
        CodeLanguage(
            id = "python", name = "Python 3", extension = "py",
            runCommand = "python3 main.py", checkBinary = "python3",
            apkPackage = "python3", aptPackage = "python3",
            template = "print('Hello from ZEROCORE Linux!')\nfor i in range(1, 6):\n    print(f'Square {i}: {i*i}')\n"
        ),
        CodeLanguage(
            id = "c", name = "C", extension = "c",
            runCommand = "gcc main.c -O2 -o /tmp/zc_c && /tmp/zc_c", checkBinary = "gcc",
            apkPackage = "gcc musl-dev", aptPackage = "gcc",
            template = "#include <stdio.h>\n\nint main(void) {\n    printf(\"Hello C from ZEROCORE!\\n\");\n    return 0;\n}\n"
        ),
        CodeLanguage(
            id = "cpp", name = "C++", extension = "cpp",
            runCommand = "g++ -std=c++17 main.cpp -O2 -o /tmp/zc_cpp && /tmp/zc_cpp", checkBinary = "g++",
            apkPackage = "g++ musl-dev", aptPackage = "g++",
            template = "#include <iostream>\n\nint main() {\n    std::cout << \"Hello C++17 from ZEROCORE!\" << std::endl;\n    return 0;\n}\n"
        ),
        CodeLanguage(
            id = "javascript", name = "JavaScript", extension = "js",
            runCommand = "node main.js", checkBinary = "node",
            apkPackage = "nodejs", aptPackage = "nodejs",
            template = "console.log('Hello Node.js from ZEROCORE!');\nconsole.log([1,2,3,4,5].map(x => x * x));\n"
        ),
        CodeLanguage(
            id = "typescript", name = "TypeScript", extension = "ts",
            runCommand = "npx ts-node main.ts", checkBinary = "node",
            apkPackage = "nodejs npm", aptPackage = "nodejs npm",
            template = "const greet = (name: string): string => `Hello \${name} from ZEROCORE!`;\nconsole.log(greet('TypeScript'));\n"
        ),
        CodeLanguage(
            id = "bash", name = "Bash / Shell", extension = "sh",
            runCommand = "sh main.sh", checkBinary = "sh",
            apkPackage = "bash", aptPackage = "bash",
            template = "#!/bin/sh\necho \"Hello from $(uname -srm)\"\ncat /etc/os-release | head -n 3\n"
        ),
        CodeLanguage(
            id = "java", name = "Java", extension = "java",
            runCommand = "javac Main.java && java Main", checkBinary = "javac",
            apkPackage = "openjdk17", aptPackage = "openjdk-17-jdk",
            template = "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello Java from ZEROCORE!\");\n    }\n}\n"
        ),
        CodeLanguage(
            id = "go", name = "Go", extension = "go",
            runCommand = "go run main.go", checkBinary = "go",
            apkPackage = "go", aptPackage = "golang-go",
            template = "package main\n\nimport \"fmt\"\n\nfunc main() {\n    fmt.Println(\"Hello Go from ZEROCORE!\")\n}\n"
        ),
        CodeLanguage(
            id = "rust", name = "Rust", extension = "rs",
            runCommand = "rustc main.rs -o /tmp/zc_rs && /tmp/zc_rs", checkBinary = "rustc",
            apkPackage = "rust", aptPackage = "rustc",
            template = "fn main() {\n    println!(\"Hello Rust from ZEROCORE!\");\n}\n"
        ),
        CodeLanguage(
            id = "php", name = "PHP", extension = "php",
            runCommand = "php main.php", checkBinary = "php",
            apkPackage = "php", aptPackage = "php-cli",
            template = "<?php\necho \"Hello PHP from ZEROCORE!\\n\";\n"
        ),
        CodeLanguage(
            id = "ruby", name = "Ruby", extension = "rb",
            runCommand = "ruby main.rb", checkBinary = "ruby",
            apkPackage = "ruby", aptPackage = "ruby",
            template = "puts 'Hello Ruby from ZEROCORE!'\n"
        ),
        CodeLanguage(
            id = "lua", name = "Lua", extension = "lua",
            runCommand = "lua main.lua", checkBinary = "lua",
            apkPackage = "lua5.4", aptPackage = "lua5.4",
            template = "print('Hello Lua from ZEROCORE!')\n"
        ),
        CodeLanguage(
            id = "perl", name = "Perl", extension = "pl",
            runCommand = "perl main.pl", checkBinary = "perl",
            apkPackage = "perl", aptPackage = "perl",
            template = "print \"Hello Perl from ZEROCORE!\\n\";\n"
        ),
        CodeLanguage(
            id = "sql", name = "SQL (SQLite)", extension = "sql",
            runCommand = "sqlite3 :memory: < main.sql", checkBinary = "sqlite3",
            apkPackage = "sqlite", aptPackage = "sqlite3",
            template = "CREATE TABLE dev (id INT, name TEXT);\nINSERT INTO dev VALUES (1, 'ZEROCORE'), (2, 'PRoot');\nSELECT * FROM dev;\n"
        ),
        CodeLanguage(
            id = "r", name = "R", extension = "R",
            runCommand = "Rscript main.R", checkBinary = "Rscript",
            apkPackage = "R", aptPackage = "r-base",
            template = "cat('Hello R from ZEROCORE!\\n')\nprint(mean(c(10, 20, 30, 40)))\n"
        ),
        CodeLanguage(
            id = "html", name = "HTML / CSS / JS (Web Preview)", extension = "html",
            runCommand = "WEBVIEW", checkBinary = "",
            apkPackage = "", aptPackage = "",
            isWebPreview = true,
            template = """<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<style>
  body { background:#0B0D17; color:#F1F5F9; font-family:sans-serif; padding:24px; text-align:center; }
  button { background:#8B5CF6; color:#fff; border:none; padding:12px 20px; border-radius:10px; font-size:15px; }
</style>
</head>
<body>
  <h2>ZEROCORE Live Web</h2>
  <p id="out">Tap the button below!</p>
  <button onclick="document.getElementById('out').innerText='JS ran at ' + new Date().toLocaleTimeString()">Run JS</button>
</body>
</html>
"""
        )
    )

    fun fileNameFor(lang: CodeLanguage): String = if (lang.id == "java") "Main.java" else "main.${lang.extension}"
}
