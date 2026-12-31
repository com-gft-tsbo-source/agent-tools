---
id: NOTE-01MB72E7EG8BN4TB3Q3YEQX4J4
handle: NOTE-0001
type: research-note
title: What a Legacy Toolchain reveals about the sources
status: approved
revision: 149
content-revision: 147
created: 2026-12-31T22:09:59.764574127Z
updated: 2026-12-31T22:26:55.759115581Z
author: agent:researcher
refs:
  - id: TICKET-01MB7243AYD4W1MG2E15E5VP53
    rel: derives-from
    handle: TICKET-0220
question: Which facts about source code can its own compilers, linkers, build tools
  and common analysers report, in which format, and at what price?
sources:
  - title: clangd documentation, Compile commands
    accessed: 2026-12-31
    url: https://clangd.llvm.org/design/compile-commands
  - title: JSON Compilation Database Format Specification - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/JSONCompilationDatabase.html
  - title: LLVM source, clang/include/clang/AST/JSONNodeDumper.h (main)
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/llvm/llvm-project/main/clang/include/clang/AST/JSONNodeDumper.h
  - title: Developer Options (The GNU Fortran Compiler)
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gfortran/Developer-Options.html
  - title: The javac Command
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html
  - title: Plugin (Java SE 21 & JDK 21)
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/Plugin.html
  - title: OpenJDK 21 source, com.sun.tools.javac.main.Main
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/jdk.compiler/share/classes/com/sun/tools/javac/main/Main.java
  - title: OpenJDK 21 source, com.sun.tools.javac.processing.JavacProcessingEnvironment
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/jdk.compiler/share/classes/com/sun/tools/javac/processing/JavacProcessingEnvironment.java
  - title: LLVM source, clang-c/Index.h, the libclang API (main)
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/llvm/llvm-project/main/clang/include/clang-c/Index.h
  - title: IBM Enterprise COBOL for z/OS 6.4 Programming Guide, SC27-8714-03 (PDF)
    accessed: 2026-12-31
    url: https://publibfp.dhe.ibm.com/epubs/pdf/igy6pg40.pdf
  - title: Oracle Database 19c Development Guide, Using PL/Scope
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/database/oracle/oracle-database/19/adfns/plscope.html
  - title: Preprocessor Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Preprocessor-Options.html
  - title: Clang command line argument reference - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/ClangCommandLineReference.html
  - title: Preprocessor Output (The C Preprocessor)
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/cpp/Preprocessor-Output.html
  - title: Overall Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Overall-Options.html
  - title: clang - the Clang C, C++, and Objective-C compiler - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/CommandGuide/clang.html
  - title: Developer Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Developer-Options.html
  - title: GCC source, gcc/toplev.cc (master, GitHub mirror)
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/gcc-mirror/gcc/master/gcc/toplev.cc
  - title: Warning Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Warning-Options.html
  - title: Diagnostic Message Formatting Options (Using the GNU Compiler Collection
      (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Diagnostic-Message-Formatting-Options.html
  - title: Frequently Asked Questions (FAQ) - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/FAQ.html
  - title: Libclang tutorial - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/LibClang.html
  - title: 3.1. Debug Checks - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/analyzer/developer-docs/DebugChecks.html
  - title: clangd documentation, The clangd index
    accessed: 2026-12-31
    url: https://clangd.llvm.org/design/indexing
  - title: /sourceDependencies (Report source-level dependencies) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/sourcedependencies?view=msvc-170
  - title: /showIncludes (List include files) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/showincludes-list-include-files?view=msvc-170
  - title: /P (Preprocess to a File) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/p-preprocess-to-a-file?view=msvc-170
  - title: /FA, /Fa (Listing file) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/fa-fa-listing-file?view=msvc-170
  - title: /FR, /Fr (Name SBR file) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/fr-fr-create-dot-sbr-file?view=msvc-170
  - title: /Zs (Syntax Check Only) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/zs-syntax-check-only?view=msvc-170
  - title: Clang Compiler User’s Manual - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/UsersManual.html
  - title: Clang Plugins - Clang
    accessed: 2026-12-31
    url: https://clang.llvm.org/docs/ClangPlugins.html
  - title: clangd documentation, System headers
    accessed: 2026-12-31
    url: https://clangd.llvm.org/guides/system-headers
  - title: jdk.compiler (Java SE 21 & JDK 21)
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/module-summary.html
  - title: JavacTask (Java SE 21 & JDK 21)
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/JavacTask.html
  - title: Trees (Java SE 21 & JDK 21)
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/Trees.html
  - title: The jdeps Command
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/specs/man/jdeps.html
  - title: The javap Command
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/specs/man/javap.html
  - title: The jdeprscan Command
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/specs/man/jdeprscan.html
  - title: java-callgraph README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/gousiosg/java-callgraph/master/README.md
  - title: SootUp README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/soot-oss/SootUp/develop/README.md
  - title: WALA README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/wala/WALA/master/README.md
  - title: Eclipse JDT documentation, Using the batch compiler
    accessed: 2026-12-31
    url: https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.user/tasks/task-using_batch_compiler.htm
  - title: Processor (Java SE 21 & JDK 21)
    accessed: 2026-12-31
    url: https://docs.oracle.com/en/java/javase/21/docs/api/java.compiler/javax/annotation/processing/Processor.html
  - title: JDK 23 Release Notes, Important Changes, and Information
    accessed: 2026-12-31
    url: https://www.oracle.com/java/technologies/javase/23-relnote-issues.html
  - title: Java Virtual Machine Specification SE 21, Chapter 4
    accessed: 2026-12-31
    url: https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html
  - title: Java Language Specification SE 21, Chapter 13
    accessed: 2026-12-31
    url: https://docs.oracle.com/javase/specs/jls/se21/html/jls-13.html
  - title: ast — Abstract syntax trees — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/ast.html
  - title: symtable — Access to the compiler’s symbol tables — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/symtable.html
  - title: pyclbr — Python module browser support — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/pyclbr.html
  - title: modulefinder — Find modules used by a script — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/modulefinder.html
  - title: CPython 3.14 source, Lib/modulefinder.py
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/python/cpython/3.14/Lib/modulefinder.py
  - title: dis — Disassembler for Python bytecode — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/dis.html
  - title: The mypy command line - mypy 2.5.0 documentation
    accessed: 2026-12-31
    url: https://mypy.readthedocs.io/en/stable/command_line.html
  - title: Automatic stub generation (stubgen) - mypy 2.5.0 documentation
    accessed: 2026-12-31
    url: https://mypy.readthedocs.io/en/stable/stubgen.html
  - title: Pyright documentation, Command-line
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/microsoft/pyright/main/docs/command-line.md
  - title: Pyan README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/Technologicat/pyan/master/README.md
  - title: Extending and integrating mypy - mypy 2.5.0 documentation
    accessed: 2026-12-31
    url: https://mypy.readthedocs.io/en/stable/extending_mypy.html
  - title: Pyright documentation, Differences from mypy
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/microsoft/pyright/main/docs/mypy-comparison.md
  - title: Pyright documentation, Import resolution
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/microsoft/pyright/main/docs/import-resolution.md
  - title: site — Site-specific configuration hook — Python 3.15.3 documentation
    accessed: 2026-12-31
    url: https://docs.python.org/3/library/site.html
  - title: TypeScript wiki, Using the Compiler API
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/wiki/microsoft/TypeScript/Using-the-Compiler-API.md
  - title: 'TypeScript: Documentation - Type Checking JavaScript Files'
    accessed: 2026-12-31
    url: https://www.typescriptlang.org/docs/handbook/type-checking-javascript-files.html
  - title: 'TypeScript: Documentation - tsc CLI Options'
    accessed: 2026-12-31
    url: https://www.typescriptlang.org/docs/handbook/compiler-options.html
  - title: Command-line API - Node.js v26.15.1 Documentation
    accessed: 2026-12-31
    url: https://nodejs.org/api/cli.html
  - title: npm documentation, npm-ls
    accessed: 2026-12-31
    url: https://docs.npmjs.com/cli/v11/commands/npm-ls
  - title: esbuild - API
    accessed: 2026-12-31
    url: https://esbuild.github.io/api/
  - title: esbuild - Plugins
    accessed: 2026-12-31
    url: https://esbuild.github.io/plugins/
  - title: Stats Data - webpack
    accessed: 2026-12-31
    url: https://webpack.js.org/api/stats/
  - title: Getting Started - webpack
    accessed: 2026-12-31
    url: https://webpack.js.org/guides/getting-started/
  - title: Configuration Files - ESLint - Pluggable JavaScript Linter
    accessed: 2026-12-31
    url: https://eslint.org/docs/latest/use/configure/configuration-files
  - title: dependency-cruiser documentation, Command line interface
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sverweij/dependency-cruiser/main/doc/cli.md
  - title: Announcing TypeScript 7.0 - TypeScript
    accessed: 2026-12-31
    url: https://devblogs.microsoft.com/typescript/announcing-typescript-7-0/
  - title: 'TypeScript: TSConfig Reference - Docs on every TSConfig option'
    accessed: 2026-12-31
    url: https://www.typescriptlang.org/tsconfig/
  - title: npm documentation, scripts
    accessed: 2026-12-31
    url: https://docs.npmjs.com/cli/v11/using-npm/scripts
  - title: npm documentation, npm-ci
    accessed: 2026-12-31
    url: https://docs.npmjs.com/cli/v11/commands/npm-ci
  - title: Options (LD)
    accessed: 2026-12-31
    url: https://sourceware.org/binutils/docs/ld/Options.html
  - title: /MAP (Generate Mapfile) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/map-generate-mapfile?view=msvc-170
  - title: /VERBOSE (Print progress messages) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/verbose-print-progress-messages?view=msvc-170
  - title: nm (GNU Binary Utilities)
    accessed: 2026-12-31
    url: https://sourceware.org/binutils/docs/binutils/nm.html
  - title: readelf (GNU Binary Utilities)
    accessed: 2026-12-31
    url: https://sourceware.org/binutils/docs/binutils/readelf.html
  - title: objdump (GNU Binary Utilities)
    accessed: 2026-12-31
    url: https://sourceware.org/binutils/docs/binutils/objdump.html
  - title: llvm-readobj - LLVM Object Reader - LLVM
    accessed: 2026-12-31
    url: https://llvm.org/docs/CommandGuide/llvm-readobj.html
  - title: DUMPBIN options (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/dumpbin-options?view=msvc-170
  - title: /SYMBOLS (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/symbols?view=msvc-170
  - title: /DEPENDENTS (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/cpp/build/reference/dependents?view=msvc-170
  - title: Debug Interface Access SDK - Visual Studio (Windows) (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/debugger/debug-interface-access/debug-interface-access-sdk?view=vs-2022
  - title: CMAKE_EXPORT_COMPILE_COMMANDS — CMake 4.5.2 Documentation
    accessed: 2026-12-31
    url: https://cmake.org/cmake/help/latest/variable/CMAKE_EXPORT_COMPILE_COMMANDS.html
  - title: execute_process — CMake 4.5.2 Documentation
    accessed: 2026-12-31
    url: https://cmake.org/cmake/help/latest/command/execute_process.html
  - title: cmake-file-api(7) — CMake 4.5.2 Documentation
    accessed: 2026-12-31
    url: https://cmake.org/cmake/help/latest/manual/cmake-file-api.7.html
  - title: cmake(1) — CMake 4.5.2 Documentation
    accessed: 2026-12-31
    url: https://cmake.org/cmake/help/latest/manual/cmake.1.html
  - title: The Ninja build system
    accessed: 2026-12-31
    url: https://ninja-build.org/manual.html
  - title: Meson documentation, IDE integration
    accessed: 2026-12-31
    url: https://mesonbuild.com/IDE-integration.html
  - title: Action Graph Query (aquery) - Bazel Documentation
    accessed: 2026-12-31
    url: https://bazel.build/query/aquery
  - title: GNU Make manual, source doc/make.texi (GitHub mirror)
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/mirror/make/master/doc/make.texi
  - title: Bear README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/rizsotto/Bear/master/README.md
  - title: dependency:tree – Apache Maven Dependency Plugin
    accessed: 2026-12-31
    url: https://maven.apache.org/plugins/maven-dependency-plugin/tree-mojo.html
  - title: help:effective-pom – Apache Maven Help Plugin
    accessed: 2026-12-31
    url: https://maven.apache.org/plugins/maven-help-plugin/effective-pom-mojo.html
  - title: Using Extensions – Maven
    accessed: 2026-12-31
    url: https://maven.apache.org/guides/mini/guide-using-extensions.html
  - title: dependency:analyze – Apache Maven Dependency Plugin
    accessed: 2026-12-31
    url: https://maven.apache.org/plugins/maven-dependency-plugin/analyze-mojo.html
  - title: Gradle User Manual, Build Lifecycle
    accessed: 2026-12-31
    url: https://docs.gradle.org/current/userguide/build_lifecycle.html
  - title: Gradle User Manual, Command-Line Interface
    accessed: 2026-12-31
    url: https://docs.gradle.org/current/userguide/command_line_interface.html
  - title: Gradle User Manual, Viewing Dependencies
    accessed: 2026-12-31
    url: https://docs.gradle.org/current/userguide/viewing_debugging_dependencies.html
  - title: Gradle User Manual, Tooling API
    accessed: 2026-12-31
    url: https://docs.gradle.org/current/userguide/tooling_api.html
  - title: MSBuild Command-Line Reference - MSBuild (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/msbuild/msbuild-command-line-reference?view=vs-2022
  - title: How MSBuild builds projects - MSBuild (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/msbuild/build-process-overview?view=vs-2022
  - title: Obtaining Build Logs with MSBuild - MSBuild (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/msbuild/obtaining-build-logs-with-msbuild?view=vs-2022
  - title: Installation Report - pip documentation v26.3.1
    accessed: 2026-12-31
    url: https://pip.pypa.io/en/stable/reference/installation-report/
  - title: pip install - pip documentation v26.3.1
    accessed: 2026-12-31
    url: https://pip.pypa.io/en/stable/cli/pip_install/
  - title: Build System Interface - pip documentation v26.3.1
    accessed: 2026-12-31
    url: https://pip.pypa.io/en/stable/reference/build-system/
  - title: PEP 517 – A build-system independent format for source trees - peps.python.org
    accessed: 2026-12-31
    url: https://peps.python.org/pep-0517/
  - title: Code Gen Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Code-Gen-Options.html
  - title: Debugging Options (Using the GNU Compiler Collection (GCC))
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gcc/Debugging-Options.html
  - title: Maven Wrapper – Apache Maven Wrapper
    accessed: 2026-12-31
    url: https://maven.apache.org/tools/wrapper/
  - title: Gradle User Manual, Gradle Wrapper
    accessed: 2026-12-31
    url: https://docs.gradle.org/current/userguide/gradle_wrapper.html
  - title: IBM High Level Assembler Programmer's Guide, Version 1 Release 6, SC26-4941-06
      (PDF)
    accessed: 2026-12-31
    url: https://publibz.boulder.ibm.com/epubs/pdf/asmp1021.pdf
  - title: IBM iSeries CL Commands Volume 12, V5R2, DSPPGMREF (PDF)
    accessed: 2026-12-31
    url: https://public.dhe.ibm.com/systems/power/docs/systemi/v5r2/en_US/Vol12commands.pdf
  - title: GnuCOBOL Manual
    accessed: 2026-12-31
    url: https://gnucobol.sourceforge.io/doc/gnucobol.html
  - title: VSI C User Manual — VMS Software, Inc.
    accessed: 2026-12-31
    url: https://docs.vmssoftware.com/vsi-c-user-s-guide-for-openvms-systems/
  - title: Interoperability Options (The GNU Fortran Compiler)
    accessed: 2026-12-31
    url: https://gcc.gnu.org/onlinedocs/gfortran/Interoperability-Options.html
  - title: ctags — Universal Ctags 0.3.0 documentation
    accessed: 2026-12-31
    url: https://docs.ctags.io/en/latest/man/ctags.1.html
  - title: ctags-json-output — Universal Ctags 0.3.0 documentation
    accessed: 2026-12-31
    url: https://docs.ctags.io/en/latest/man/ctags-json-output.5.html
  - title: Option files — Universal Ctags 0.3.0 documentation
    accessed: 2026-12-31
    url: https://docs.ctags.io/en/latest/option-file.html
  - title: cscope(1) — cscope — Debian bookworm — Debian Manpages
    accessed: 2026-12-31
    url: https://manpages.debian.org/bookworm/cscope/cscope.1.en.html
  - title: srcML, About
    accessed: 2026-12-31
    url: https://www.srcml.org/about.html
  - title: Introduction - Tree-sitter
    accessed: 2026-12-31
    url: https://tree-sitter.github.io/tree-sitter/
  - title: SCIP README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip/main/README.md
  - title: SCIP CLI reference
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip/main/docs/CLI.md
  - title: SCIP schema, scip.proto
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip/main/scip.proto
  - title: scip-clang README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip-clang/main/README.md
  - title: scip-java documentation, Getting started
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip-java/main/docs/getting-started.md
  - title: scip-python README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip-python/scip/README.md
  - title: scip-typescript README
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/sourcegraph/scip-typescript/main/README.md
  - title: LSIF Specification 0.6.0
    accessed: 2026-12-31
    url: https://microsoft.github.io/language-server-protocol/specifications/lsif/0.6.0/specification/
  - title: Language Server Protocol Specification 3.17
    accessed: 2026-12-31
    url: https://microsoft.github.io/language-server-protocol/specifications/lsp/3.17/specification/
  - title: Frontends - Joern Documentation
    accessed: 2026-12-31
    url: https://docs.joern.io/frontends/
  - title: GitHub CodeQL Terms and Conditions (LICENSE.md of codeql-cli-binaries)
    accessed: 2026-12-31
    url: https://raw.githubusercontent.com/github/codeql-cli-binaries/main/LICENSE.md
  - title: CodeQL code scanning for compiled languages - GitHub Docs
    accessed: 2026-12-31
    url: https://docs.github.com/en/code-security/code-scanning/creating-an-advanced-setup-for-code-scanning/codeql-code-scanning-for-compiled-languages
  - title: CodeQL build options and steps for compiled languages - GitHub Docs
    accessed: 2026-12-31
    url: https://docs.github.com/en/code-security/reference/code-scanning/codeql/codeql-build-options-and-steps-for-compiled-languages
  - title: Build Scripts - The Cargo Book
    accessed: 2026-12-31
    url: https://doc.rust-lang.org/cargo/reference/build-scripts.html
  - title: Procedural macros - The Rust Reference
    accessed: 2026-12-31
    url: https://doc.rust-lang.org/reference/procedural-macros.html
  - title: cargo metadata - The Cargo Book
    accessed: 2026-12-31
    url: https://doc.rust-lang.org/cargo/commands/cargo-metadata.html
  - title: Use property functions to call .NET methods - MSBuild (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/msbuild/property-functions?view=vs-2022
  - title: Create MSBuild inline tasks - MSBuild (Microsoft Learn)
    accessed: 2026-12-31
    url: https://learn.microsoft.com/en-us/visualstudio/msbuild/msbuild-inline-tasks?view=vs-2022
submitted:
  by: agent:researcher
  at: 2026-12-31T22:21:13.237446447Z
  revision: 148
approved:
  by: human:brunko
  at: 2026-12-31T22:26:55.758849358Z
  revision: 149
---
# What a Legacy Toolchain reveals about the sources

## Question

Which facts about source code can its own compilers, linkers, build tools and common analysers report, in which format, how stable, with which preconditions, and which of those commands run code of the project?

The answer prepares [Facts from the Legacy Toolchain](../../roadmap/ticket/TICKET-0221-facts-from-the-legacy-toolchain.md), [Building Legacy Source on a copy](../../roadmap/ticket/TICKET-0222-building-legacy-source-on-a-copy.md) and [Tailoring as the first step of a Transformation](../../roadmap/ticket/TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md). The regex Extractors already find declarations and imports, so calls, resolved types, preprocessor and include information, link-level facts and build options weigh most here.

In scope: C/C++ (GCC, Clang, MSVC), Java, Python, JavaScript/TypeScript, linkers and binary tools, build tools, examples of older and proprietary compilers, and language-independent index formats. Out of scope: C# and other languages, except as examples; running the program or its tests; any decision of the three tickets.

Everything here comes from documentation or published source code. **No command was run.** The documentation read is the current one; an old toolchain may lack an option or behave differently.

## Findings

Each claim ends with the numbers of its sources. Where a table names one source for a row, it covers the whole row.

### In short

- **Compiler options are the key to C/C++.** Without the include paths, macros and language variant of the build, a C/C++ parser fails or reads other code than the build does. The common form for them is `compile_commands.json`. [1] [2] (confidence: observed)
- **The best sources of `calls`** are Clang's AST for C/C++, GCC's `-fcallgraph-info` where only GCC compiles the code, the Compiler Tree API or bytecode for Java, and the TypeScript compiler API. Python has no equivalent of its own. (confidence: inferred from the tables below)
- **Few outputs are promised to be stable.** Those with a versioned or declared-stable format include the CMake file API, pip's report, MSVC's `/sourceDependencies` and `ctags` JSON. The AST and debugging dumps of Clang, GCC, `gfortran` and `javac -Xprint` expressly are not, or are meant for debugging. [3] [4] [5]
- **"Analysis only" is not the same as "runs no project code".** Reading a Gradle, CMake or Make build runs project code even with a dry-run option; `javac` looks for annotation processors and self-starting plug-ins on the class path; `stubgen` imports modules; ESLint and webpack configurations are programs. See [What can run project code](#what-can-run-project-code).
- **`javac -proc:none` alone is not enough.** A `javac` plug-in on the processor path or class path can start itself through `autoStart`, and the JDK 21 source starts plug-ins without looking at `-proc`. [6] [7] [8] (confidence: inferred from the source, not tried)
- **A compiler sees one configuration.** Clang can report exactly which lines the preprocessor skipped, which makes the coverage measurable by line, not only by file. [9] (confidence: observed)
- **Some older and proprietary compilers report more than modern ones.** Enterprise COBOL writes a documented, record-based file with symbols, references, copybooks, tokens and the parse tree; Oracle's PL/Scope puts calls and assignments into queryable views. [10] [11]

### Reading the tables

| Column | Values |
|---|---|
| Needs | **F** the file alone · **D** also its headers or dependencies · **O** also the options of the build · **B** products of a finished build |
| Runs project code | **no** · **if named**: only when an option, path or configuration taken from the project names a plug-in, processor or program · **yes**: as part of its normal work |
| To JSON Lines | **easy**: JSON or one record per line · **medium**: regular text or a tree to walk · **hard**: binary, layout-oriented or needs a program against an API |

"To JSON Lines" is a judgement (inferred) throughout, and so is "Runs project code: no" unless a source is given: it means that the documentation describes no such mechanism. "If named" follows from the plug-in options of GCC, Clang and `ld`; for MSVC and its linker it is assumed.

### Comparison

| Source | Facts (kinds of the Fact Base) | Format | Stability | Needs | Runs project code | To JSON Lines |
|---|---|---|---|---|---|---|
| GCC, Clang `-M`/`-MM`, `-H` | `imports` (includes) | make rule, indented text | long-documented option | D O | if named | easy |
| GCC, Clang `-E`, `-dM`, `-dU` | macros, active code | text with linemarkers | documented | D O | if named | medium |
| GCC `-fcallgraph-info` | `calls` with file, line, column | VCG text | format named, not promised | D O | if named | medium |
| Clang `-ast-dump=json` | symbols, types, `calls` | JSON | none between major releases | D O | if named | medium (large) |
| libclang | the same, plus skipped ranges | C API, Python bindings | "relatively stable" | D O | if named | medium |
| MSVC `/sourceDependencies` | `imports` | JSON with version | versioned | D O | if named | easy |
| MSVC `/showIncludes`, `/P`, `/FAcs` | includes, active code, machine code | text | documented | D O | if named | medium |
| Java Compiler Tree API | symbols, types, `calls` | Java API | supported JDK module | D, source path | see [Java](#java) | medium |
| `jdeps` | class and package `depends-on` | text, DOT | documented | B | no | easy |
| `javap -c -l -p` | `calls`, field `reads`/`writes` with lines | text | documented as output of a disassembler | B | no | medium |
| Python `ast`, `symtable` | symbols, scopes, syntactic calls | Python objects | grammar changes per release | F | no | easy |
| mypy, pyright | diagnostics, not a fact export | JSON | documented | D | see [Python](#python) | easy, but little gain |
| TypeScript compiler API | symbols, types, `calls` | JavaScript API | 6.0 and older; replaced from 7.1 | D O | no | medium |
| `tsc --explainFiles`, `--showConfig` | files, reasons, options | text, JSON | documented | D O | no | easy |
| esbuild metafile, webpack stats | module `imports` | JSON | documented | D O | esbuild CLI no, webpack yes | easy |
| Linker map, `--cref` | object, symbol, who pulled it in | text | "easily processed by a script" (`--cref`) | B (objects) | if named | medium |
| `nm`, `readelf`, `objdump`, `dumpbin` | defined and undefined symbols, needed libraries | text; `llvm-readobj` also JSON | documented | B | no | easy to medium |
| `compile_commands.json` | sources, options per file | JSON | specified | from CMake, Ninja, Meson, Bear, `clang -MJ` | depends on the producer | easy |
| CMake file API | targets, sources, `depends-on`, options | JSON | versioned per object kind | configured build tree | yes (configure) | easy |
| `mvn dependency:tree`, `help:effective-pom` | `depends-on`, effective build | JSON, XML | documented | D, network | if named (extensions) | easy |
| Gradle `dependencies`, Tooling API | `depends-on`, projects | text, Java API | documented | D, network | yes | medium |
| `make -n -p` | commands, rules, variables | text | documented | environment | yes | medium |
| MSBuild `-getItem`, `-preprocess`, `-bl` | items, properties, imports; full log | JSON or XML, binary log | documented | D; `-bl` a build | see [Build tools](#build-tools) | easy; `-bl` hard |
| COBOL `ADATA`, PL/Scope | symbols, references, `calls`, copybooks | binary records, database views | documented record layouts | D O | if named (exits), no | medium, easy |
| SCIP, LSIF | definitions, references | Protobuf, JSON | versioned specification | per indexer | per indexer | easy (`scip print --json`) |
| Universal Ctags | `defines`, some references | JSON Lines | versioned | F | no | easy |

### C and C++

| Command | Facts | Notes and limits |
|---|---|---|
| `gcc -M`, `-MM`, `-MD` | all included files, with or without system headers | one make rule per source; no line of the `#include`. `-MG` accepts missing headers as generated ones, which helps with incomplete sources, but suppresses preprocessed output. [12] |
| `gcc -H`, `clang -H` | include tree by indentation | who includes whom; Clang's `-fshow-skipped-includes` adds includes skipped by guards. [12] [13] |
| `gcc -E` | code after preprocessing | linemarkers `# line file flags` lead back to the original file and line and mark system headers. [14] |
| `gcc -E -dM`, `-dD`, `-dU`, `-dI` | macro definitions; `-dU`: only macros expanded or tested by a directive; `-dI`: the `#include` lines | `-dU` is the closest thing to "which configuration macros does this file depend on". [12] |
| `gcc -###`, `clang -###` | the exact sub-commands, not executed | turns driver options into real compiler options. [15] [16] |
| `gcc -fcallgraph-info` | call graph per object file | VCG. In the current source each edge carries caller, callee and `file:line:column` of the call; calls through pointers go to one node `__indirect_call`. [17] [18] With `-flto` it appears only at link time. [17] |
| `gcc -fdump-tree-*`, `-fdump-ipa-cgraph`, `-fdump-lang-*` | intermediate code, call graph after optimisation, C++ class data | described as dumps for debugging; avoid for Facts. [17] |
| `gcc -fsyntax-only` | errors only | a cheap test whether a file compiles with the options found. [19] Diagnostics are available as SARIF 2.1.0. [20] |
| `clang -Xclang -ast-dump=json -fsyntax-only` | syntax tree with types and resolved references | "no implied stability for the content or format of the dump between major releases"; also not promised to be complete. [3] `-ast-dump` is a `-cc1` option, which are "not guaranteed to be stable". [21] |
| libclang | cursors, types, referenced declaration, virtual calls, skipped ranges | made for tools, "relatively stable from one release to the next", not the whole AST. [22] `clang_getCursorReferenced` gives the callee, `clang_Cursor_isDynamicCall` tells whether a method call is virtual, `clang_getAllSkippedRanges` lists the lines skipped by `#if`. [9] |
| `clang --analyze` with `debug.DumpCallGraph` | call graph of one translation unit | a debug checker for analyser developers. [23] |
| `clang -MJ <file>` | the compile command as a fragment of `compile_commands.json` | [2] |
| `clangd` index, `clangd-indexer` | symbols, references, relations over the whole codebase | see [Language-independent tools](#language-independent-tools-and-formats). [24] |
| `cl /sourceDependencies` | includes, modules | JSON with `Version`; from Visual Studio 2019 16.7; absolute paths; written even when non-fatal compiler errors occur. [25] |
| `cl /showIncludes` | include tree | text with a prefix, indentation per level. [26] |
| `cl /P` (`/EP`, `/C`) | preprocessed file | `#line` directives lead back to the source. [27] |
| `cl /FAcs` | assembler listing with source and machine code | [28] |
| `cl /FR` with `BSCMAKE` | browse information: symbols, references | `.sbr` files; `BSCMAKE` is still installed, but the IDE no longer uses it. [29] |
| `cl /Zs` | errors only | [30] |

- `-fcallgraph-info` is written by the code generator, so it needs a real compilation of the file (`-c` or `-S`), and inlined calls disappear with optimisation; `-O0` keeps more of them. (confidence: inferred)
- No documented MSVC option for a syntax tree was found. `clang-cl` is an alternative front end made for compatibility with `cl.exe` and can read many such projects. [31] Whether it parses a given old code base is open. (confidence: hypothesis)
- GCC loads a plug-in from `-fplugin=name.so` and starts any program through `-wrapper`; Clang loads plug-ins with `-fplugin`. [15] [32] Options taken from a project therefore need a check before they are reused. (confidence: inferred)
- `clangd` can ask the project's own compiler for its include paths, but only with `--query-driver`, because that means "executing arbitrary binaries, that might be checked-in with the project". [33]
- Macros and templates: a call may come from a macro, whose location is not that of the call; templates are resolved per instantiation. (confidence: inferred)

### Java

| Command | Facts | Notes and limits |
|---|---|---|
| Compiler Tree API (`com.sun.source`, module `jdk.compiler`) | syntax tree; after `analyze()` also elements and types | `JavacTask.parse()` needs only the file, `analyze()` completes the attribution. [34] [35] `Trees.getElement(TreePath)` gives the declared element a node refers to, so also the resolved overload of a call. [36] |
| `javac -verbose` | each class loaded and source file compiled | [5] |
| `javac -Xprint` | textual form of a type | "The format of the output could change"; without annotation processing. [5] |
| `jdeps -v`, `-R`, `-dotoutput` | dependencies between packages, classes, archives; missing ones with `--missing-deps` | reads class files; no line numbers in its documented output. [37] |
| `javap -c -l -p -v` | invoke and field instructions, line and local variable tables | reads class files. [38] |
| `jdeprscan` | uses of deprecated API | [39] |
| `java-callgraph` (`javacg-static`), SootUp, WALA | call graphs from bytecode | `javacg-static` prints one call per line with its kind (virtual, interface, special, static, dynamic). [40] SootUp and WALA offer several call graph algorithms. [41] [42] |
| Eclipse compiler (`ecj`) | a second compiler with a batch mode | log as XML with `-log x.xml`. [43] |

- **Preconditions.** `javac` needs the declaration of every type used, from source or class files. [5] Missing dependencies leave types unresolved, so calls on them stay open. (confidence: inferred)
- **Annotation processing.** Processors are found through a service lookup and run inside the compiler; without `-processorpath` the class path is searched too. Up to JDK 22 this is the default; from JDK 23 it needs an explicit option. [44] [5] [45] `-proc:none` switches it off. [5]
- **Plug-ins.** Plug-ins are found on the same path, and one whose `autoStart()` returns true starts without `-Xplugin`. [6] In JDK 21 `Main` starts plug-ins without asking for `-proc`. [7] [8] An explicit, empty `-processorpath` in addition to `-proc:none` should close this. (confidence: inferred, not tried)
- **Generated code.** Without processors, code generated by them is missing, and references to it become errors. (confidence: inferred)
- **Bytecode against source.** Bytecode shows the calls the compiler really resolved, but the line table is optional, [46] and references to compile-time constants vanish, because the value is copied. [47] Only code that was built is seen.
- Reflection, dependency injection, `ServiceLoader` and configuration in XML are invisible to all of them. (confidence: inferred)

### Python

| Command | Facts | Notes and limits |
|---|---|---|
| `ast` | tree with start and end positions | parses, runs nothing; "the abstract syntax itself might change with each Python release"; a very large or complex string can crash the interpreter. [48] |
| `python -m ast` | the same as text | [48] |
| `symtable` | scope of each identifier: local, global, free | made by the compiler from the AST. [49] |
| `pyclbr` | classes, functions, methods | reads source instead of importing, "safe to use with untrusted code". [50] |
| `modulefinder` | modules a script imports, missing ones | text report. [51] It compiles each module and scans its bytecode for imports, without running it. [52] (confidence: inferred from the source) |
| `dis` | bytecode | implementation detail without guarantees between versions. [53] |
| `mypy --output json` | diagnostics | not a list of symbols or calls. [54] |
| `stubgen` | signatures as `.pyi` | by default may import the modules; `--no-import` prevents it. [55] |
| `pyright --outputjson` | diagnostics; `--verifytypes` completeness of types; `--createstub` | [56] |
| Pyan | static call graph from source | a third-party reading of the source that states its own approximations. [57] |

- **Language version.** `ast` parses the language of the interpreter that runs it; `feature_version` reaches back only to 3.7. [48] Python 2 code therefore needs a Python 2 interpreter or another parser. (confidence: inferred)
- **Calls.** `ast` gives the text of the callee, not its target. A type checker resolves more, but neither mypy nor pyright documents an export; the route is a language server or `scip-python`. (confidence: inferred)
- **Running code.** mypy imports the plug-ins its configuration names. [58] pyright has no plug-ins, [59] but may start the configured Python interpreter to ask for its search paths. [60] An interpreter start itself runs `import` lines in `.pth` files of its environment. [61]
- `inspect` and everything else that needs an imported module runs its top-level code. (confidence: inferred)

### JavaScript and TypeScript

| Command | Facts | Notes and limits |
|---|---|---|
| Compiler API (`createProgram`, `TypeChecker`) | tree, symbols, types; resolved signature of a call | [62] Works for JavaScript with `allowJs`, with inference from assignments, `require` and JSDoc. [63] |
| `tsc --listFilesOnly`, `--explainFiles` | files of the program and why each is part of it | [64] |
| `tsc --showConfig` | effective configuration | JSON-like, instead of building. [64] |
| `tsc --traceResolution` | how each import was resolved | verbose text. [64] |
| `tsc --declaration --emitDeclarationOnly` | public signatures as `.d.ts` | [64] |
| `node --check` | syntax errors, without running | [65] |
| `npm ls --json --all` | installed dependency tree | logical tree, with missing and invalid packages. [66] |
| `esbuild --bundle --metafile=…` | each input file with its imports | JSON; plug-ins are not available from the command line. [67] [68] |
| `webpack --json` | modules, with reasons and the line that caused them | [69] The configuration is a JavaScript module and runs. [70] |
| ESLint, dependency-cruiser | findings by rule; module dependencies | `eslint.config.js` and `.dependency-cruiser.js` are programs. [71] [72] |

- **Version break.** TypeScript 7.0 ships without an API; 7.1 is announced with "a new (and different) API". Scripts against the known API need TypeScript 6.0 or older, which can be installed beside 7. [73] [62]
- `tsc` loads no code from `tsconfig.json`: `plugins` there are language service plug-ins for editors, and only for 6.0 and older. [74] So a language server may load them where `tsc` does not. (confidence: inferred)
- Type information needs `node_modules`. Installing it with npm runs lifecycle scripts, also of dependencies, unless `--ignore-scripts` is set. [75] [76]
- Not seen: `require` and `import()` with computed names, `eval`, patched prototypes; `any` ends the resolution of a call. (confidence: inferred)

### Linkers and binary tools

| Command | Facts | Notes and limits |
|---|---|---|
| `ld -Map=<file>`, `-M` | placement of objects; for each archive member, the symbol that pulled it in | through the compiler driver `-Wl,-Map=…`. [77] |
| `ld --cref` | per symbol the defining file, then all referencing files | "intentionally simple, so that it may be easily processed by a script". [77] |
| `ld --trace`, `-y <symbol>`, `--dependency-file`, `--print-gc-sections` | input files; files mentioning a symbol; inputs as a make rule; sections removed as unused | the last only with `--gc-sections`. [77] |
| `link /MAP`, `/VERBOSE:LIB` | public symbols with their object file; library search with the objects that reference a symbol | [78] [79] |
| `nm -u`, `nm -l` | undefined symbols per object; file and line from debug information | for an undefined symbol the line of a relocation that refers to it. [80] |
| `readelf -d`, `objdump -t -r -d` | needed libraries, symbols, relocations, machine code | [81] [82] |
| `llvm-readobj --elf-output-style=JSON` | the same for ELF | "intended for machine consumption". [83] |
| `dumpbin /SYMBOLS /IMPORTS /DEPENDENTS /EXPORTS` | symbols, imported functions, DLLs | files built with `/GL` allow only `/HEADERS`. [84] [85] [86] |
| DIA SDK | contents of `.pdb` files | only as an API, because the file format changes. [87] |

- Object files relate **files to symbols**, not caller to callee: `ld --cref` and `nm -u` yield `depends-on` between objects and, with debug information, single places. (confidence: inferred)
- They are the only source here that shows what is really in the product and which of several implementations was linked. (confidence: inferred)
- Linkers load plug-ins too, `ld` with `-plugin`. [77] Reading an existing binary runs nothing. (confidence: inferred)

### Build tools

| Command | Facts | Runs project code |
|---|---|---|
| `cmake -DCMAKE_EXPORT_COMPILE_COMMANDS=ON` | exact compiler calls | yes: configuring interprets `CMakeLists.txt`, and `execute_process` runs commands then. [88] [89] |
| CMake file API | targets, sources, options, dependencies, cache; versioned | yes, the reply is written by a configure run. [90] |
| `cmake --trace-expand --trace-format=json-v1`, `--graphviz` | each command with file and line, one JSON document per line; target graph | yes, as above. [91] |
| `ninja -t compdb`, `deps`, `commands`, `graph` | compile commands, header dependencies of the last build, all commands | not by the tool itself; `deps` needs a build. [92] |
| `meson introspect --targets meson.build` | targets and sources without a build directory | documented as incomplete and possibly wrong; the full `intro-*.json` need a configured build. [93] |
| `bazel aquery --output=jsonproto` | actions with command lines, inputs, outputs | works after the analysis phase, so it evaluates the build files. [94] |
| `make -n`, `-p`, `--trace` | commands, rule database, reasons | **yes, even with `-n`**: makefiles are remade, recipe lines with `+` or `$(MAKE)` run, and `$(shell …)` runs while reading. [95] |
| `bear -- <build>`; `make -n \| bear parse-sh` | `compile_commands.json` from the build, or from a dry run or saved log | the first yes, it runs the build; parsing a log no. [96] |
| `mvn dependency:tree -DoutputType=json`, `help:effective-pom` | dependencies, effective POM | not the build, but Maven loads extensions named in `.mvn/extensions.xml` and the POM. [97] [98] [99] |
| `mvn dependency:analyze` | used but undeclared dependencies | yes, runs the build up to `test-compile`. [100] |
| `gradle dependencies`, `--dry-run`, `--task-graph`, Tooling API | dependencies, tasks, models | **yes**: build and settings files are evaluated before any task; `--dry-run` disables only task actions. [101] [102] [103] [104] |
| `msbuild -getItem`, `-getProperty`, `-targets`, `-preprocess` | sources, options, targets, all imports inlined | evaluation only, "no actual build actions occur"; when targets are requested as well, the values are those after the build. [105] [106] |
| `msbuild -bl` | everything of a build, including task inputs | yes, a build; binary, read with a viewer or the API. [107] |
| `pip install --dry-run --report` | resolved dependencies; format declared stable in version 1 | yes for source packages: metadata comes from the build backend or `setup.py`; `--only-binary :all:` avoids it. [108] [109] [110] [111] |

- Compile options can also be read from products: `-frecord-gcc-switches` stores the command line in the object file, and `-grecord-gcc-switches`, on by default, stores options in the debug information. [112] [113] An existing old binary may therefore tell its own build options without a build. (confidence: inferred)
- The wrappers `mvnw` and `gradlew` are scripts in the project and download the build tool. [114] [115] Calling an installed `mvn` or `gradle` avoids that step only. (confidence: inferred)

### Older and proprietary compilers

They typically offer a compile listing with source, symbol map and cross-reference, the expanded source and, in the better case, a machine-readable side file. (confidence: inferred from the examples)

| Tool | Offers | Format |
|---|---|---|
| IBM Enterprise COBOL 6.4, `XREF`, `MAP`, `SOURCE`, `LIST` | data, procedure and program names with the lines that define and use them (`M` marks a modification, so `reads` and `writes` differ), copybooks with the file they came from, layout of data items | listing for people. [10] |
| the same, `ADATA` | options, external symbols, symbols, cross-references, tokens, parse tree, `COPY REPLACING`, library members | file of binary records with documented layout; cannot be set in the source, only as a compile parameter. [10] |
| the same, `MDECK` | source after `COPY`, `REPLACE` and `EXEC SQL INCLUDE` | source text. [10] |
| IBM High Level Assembler, `ADATA` | symbols, cross-reference of symbols, registers and macros, library members | binary records with documented layout. [116] |
| IBM i, `DSPPGMREF` | from a compiled program: files with their use (input, output, update), programs, data areas | database file with `OUTPUT(*OUTFILE)`; depends on the language, for COBOL only literal names in `CALL`. [117] |
| GnuCOBOL, `cobc -E`, `-t`, `-Xref`, `-ftsymbols` | expanded source, listing, cross-reference, symbol table | text. [118] |
| VSI C for OpenVMS, `/LIST /SHOW=(SYMBOLS,CROSS_REFERENCE)`, `/MMS_DEPENDENCIES`, `/ANALYSIS_DATA` | symbols, uses, include dependencies, data for the Source Code Analyzer | listing, make-like rules, `.ANA` files for a separate product. [119] |
| Oracle PL/Scope (`PLSCOPE_SETTINGS`) | identifiers with declaration, definition, reference, call, assignment and their place; static SQL and the places of dynamic SQL | dictionary views, so plain SQL; filled only when a unit is compiled with the setting. [11] |
| GNU Fortran, `-fc-prototypes`, `-fdump-fortran-original` | C prototypes of interfaces; parse tree | C text; the dump may change between releases. [120] [4] |

- Listings are laid out for a printer: page headers, wrapped names and columns make a parser fragile, but it is bounded work per compiler version. (confidence: inferred)
- COBOL compilers call user exits given by the `EXIT` option. [10]
- These compilers mostly run on another machine than the Workspace, so their output arrives as files. (confidence: inferred)

### Language-independent tools and formats

| Tool or format | Use | Limits |
|---|---|---|
| Universal Ctags `--output-format=json` | definitions in many languages from the file alone, one JSON object per line, with a version | references "limited to specific areas of specific languages"; no calls; JSON only if built with libjansson. [121] [122] It also reads option files below the current directory (`.ctags.d/`). [123] |
| cscope `-L -<n>` | C functions called and calling, one line each | found by text patterns, no preprocessing or types; may be wrong. [124] (limits: inferred) |
| srcML | syntax as XML, keeps comments and preprocessor directives | reads code that does not compile; resolves nothing. [125] (limits: inferred) |
| Tree-sitter | syntax tree in spite of syntax errors | no names, no types resolved. [126] (limits: inferred) |
| SCIP | definitions and references, with roles such as import, read, write | Protobuf; `scip print --json` for scripts. [127] [128] It has no caller-to-callee edge; its schema names call hierarchies as a use of the enclosing range. [129] |
| SCIP indexers | `scip-clang` needs a compilation database; [130] `scip-java` is a compiler plug-in inside the build, so it needs the build; [131] `scip-python` asks pip for the environment; [132] `scip-typescript` needs installed dependencies [133] | quality is that of the compiler behind it |
| LSIF | dump of language server answers | JSON; the older of the two formats. [134] (age: inferred) |
| LSP servers | `callHierarchy/incomingCalls`, `outgoingCalls`, references, symbols | from LSP 3.16, only if the server supports it; [135] one request per symbol, no bulk export (inferred) |
| Joern | code property graph for several languages | own frontends, parses without a build. [136] (without a build: not verified for each) |
| CodeQL | relational database of the code, own query language | **licence**: free use only for research, demonstration and open-source code; private code needs a paid licence. [137] |

- CodeQL's mode `none` for C/C++, C#, Java and Rust needs no build, but for Java it still starts Maven or Gradle to ask for dependencies, and generated code is missing. [138] [139] For Gradle that runs project code. (confidence: inferred)

### What can run project code

| Class | Commands |
|---|---|
| **Run no project code** | reading existing binaries and classes (`nm`, `readelf`, `objdump`, `dumpbin`, `javap`, `jdeps`); `ast`, `symtable`, `pyclbr`, `modulefinder`; `node --check`; `tsc`; `ctags`, `cscope`, srcML, Tree-sitter; parsing a saved build log |
| **Only if something from the project is named** | GCC and Clang (`-fplugin`, `-wrapper`, a compiler path inside the project); `clangd --query-driver`; `ld` (`-plugin`); `mypy` (`plugins`); Maven (`.mvn/extensions.xml`, POM extensions and plug-ins); `esbuild` through its API; COBOL `EXIT` |
| **By default, but can be switched off** | `javac` up to JDK 22: annotation processors (`-proc:none`); `javac` in general: self-starting plug-ins (empty `-processorpath`); `stubgen` (`--no-import`); `npm install`, `npm ci` (`--ignore-scripts`); `pip` with source packages (`--only-binary :all:`) |
| **Always, also in dry-run or query mode** | `cmake` configure and with it the file API; `make`, also `-n`, `-q` and `-t`; Gradle, every command that loads the project; `./configure`; `mvnw`, `gradlew`; ESLint, webpack, dependency-cruiser with a JavaScript configuration; `inspect` after an import |
| **A build** | `bear -- …`, `msbuild -bl`, `mvn dependency:analyze`, `scip-java`, CodeQL `autobuild` and `manual`; in Rust every compilation with `build.rs` or procedural macros |

- The table collects the statements of the sections above and is inferred where they are. `./configure` is a script of the project by its nature.
- Rust is the clearest case of code run by plain compiling: Cargo compiles and executes `build.rs`, and procedural macros run in the compiler with its rights. [140] [141] `cargo metadata` gives packages and dependencies as versioned JSON. [142]
- MSBuild evaluation runs no targets, but evaluates property functions, among them file system queries. [143] Inline tasks in a project file are source code compiled and run by a build. [144]
- Bazel evaluates build files in its own restricted language; whether repository rules start programs during `aquery` was not checked. (confidence: hypothesis)
- C++ templates, `constexpr` and C macros are evaluated by the compiler itself and start no program. (confidence: inferred)

### Blind spots of compilers

| Blind spot | Effect | What helps |
|---|---|---|
| Inactive `#if` branches | code of other platforms or features is missing | skipped ranges of libclang; several configurations; regex Facts for the rest |
| Files outside the build | dead or forgotten files look like "no Facts" | compare the files of the Scan with `compile_commands.json`, `tsc --listFilesOnly` or `javac -verbose` |
| Function pointers, virtual and interface calls | target is a set or unknown | Clang's dynamic-call flag, GCC's `__indirect_call`, invoke kinds in bytecode |
| Reflection, `eval`, injection, computed imports, dynamic SQL | no relation at all | regex Extractors over names and configuration; PL/Scope at least reports the places of dynamic SQL [11] |
| Generated code | missing without a build, or without a source file in the Scan | existing products; the build on a copy |
| Missing headers or dependencies | errors, unresolved types, fewer calls | `-MG`, `parse()` without `analyze()`, tolerant parsers |
| Optimisation | inlined or removed calls | `-O0`, or a syntax tree instead of code generation |

This table is inferred from the sections above, except where a source is given.

### Observations for the consumers

These are observations, not decisions.

For [Facts from the Legacy Toolchain](../../roadmap/ticket/TICKET-0221-facts-from-the-legacy-toolchain.md):

- Coverage has two levels. "File compiled in configuration X" comes from the compile commands; "lines skipped in configuration X" only from the preprocessor or libclang.
- Compiler names and regex names differ: mangled or signature-bearing names, one symbol declared in many translation units, macros located at their expansion. A shared key for the same symbol will not come for free; path and line are the common ground.
- The same header is reported by every file that includes it, so the output of a C/C++ run needs deduplication.
- Many answers lie outside the Scan: system headers, JDK classes, `node_modules`, generated files. The tools report them with absolute paths, or with those of the build directory.
- A call has degrees of certainty: resolved, one of several (virtual), unknown (pointer). Only the first fits "a relation is written only when its target is unambiguous".
- Hashes of the sources are in none of the outputs above, as far as documented. Output brought from another machine needs a list of file hashes made there, beside the compiler's version and options.
- Existing binaries, listings and build logs give Facts without a build, but may belong to another state of the sources.

For [Building Legacy Source on a copy](../../roadmap/ticket/TICKET-0222-building-legacy-source-on-a-copy.md):

- The line "without a build" does not separate safe from unsafe: `make -n`, `gradle dependencies` and `cmake` configure run project code, while compiling one C file with checked options does not.
- The list [What can run project code](#what-can-run-project-code) offers four classes a rule could refer to. The third depends on options that are easily forgotten.
- Asking for dependencies (`mvn`, `gradle`, `npm`, `pip`) usually needs the network, independent of whether project code runs.
- Paths of a copy appear in `compile_commands.json`, dependency files, debug information and PDBs, and have to be mapped back.
- Partial success is normal and usable: compile commands, dependency files and class files exist for each part that was built.

For [Tailoring as the first step of a Transformation](../../roadmap/ticket/TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md):

- A sensible order of effort per language family: (1) existing products, logs and listings; (2) build options; (3) includes and dependencies; (4) syntax tree with types and calls; (5) a build.
- The gain is largest for C/C++ and Java, where calls get resolved; for Python and untyped JavaScript it is smaller.
- Guidance should name the version of the tool: the TypeScript API, annotation processing in JDK 23 and `/sourceDependencies` all depend on it.
- Missing tools worth proposing are mostly small: Clang beside GCC or MSVC, a JDK beside a JRE, Bear for Make builds, Universal Ctags.

### Not verified

- Nothing was tried. The self-starting `javac` plug-in, the empty `-processorpath` and the content of `-fcallgraph-info` rest on reading the source of one version.
- How old versions behave: GCC before `-fcallgraph-info`, Visual C++ before 2019, JDK 8 and older, Python 2. The current manuals say little about it.
- IBM's online documentation refused automated access; the statements rest on the PDF manuals (for IBM i on that of V5R2). Micro Focus COBOL has an `XREF` directive for its listing according to search results only; its manual was not accessible.
- PL/I, RPG, Delphi, Ada and the compilers of other vendors were not examined.
- Quality of the call graphs of the third-party tools (Pyan, `java-callgraph`, Joern, SCIP indexers) on real code.
- Terms of use of the proprietary compilers for tools derived from their output; only CodeQL's licence was read, and this is no legal advice.

## Sources

1. clangd documentation, Compile commands, https://clangd.llvm.org/design/compile-commands, accessed 2026-12-31
2. JSON Compilation Database Format Specification - Clang, https://clang.llvm.org/docs/JSONCompilationDatabase.html, accessed 2026-12-31
3. LLVM source, clang/include/clang/AST/JSONNodeDumper.h (main), https://raw.githubusercontent.com/llvm/llvm-project/main/clang/include/clang/AST/JSONNodeDumper.h, accessed 2026-12-31
4. Developer Options (The GNU Fortran Compiler), https://gcc.gnu.org/onlinedocs/gfortran/Developer-Options.html, accessed 2026-12-31
5. The javac Command, https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html, accessed 2026-12-31
6. Plugin (Java SE 21 & JDK 21), https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/Plugin.html, accessed 2026-12-31
7. OpenJDK 21 source, com.sun.tools.javac.main.Main, https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/jdk.compiler/share/classes/com/sun/tools/javac/main/Main.java, accessed 2026-12-31
8. OpenJDK 21 source, com.sun.tools.javac.processing.JavacProcessingEnvironment, https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/jdk.compiler/share/classes/com/sun/tools/javac/processing/JavacProcessingEnvironment.java, accessed 2026-12-31
9. LLVM source, clang-c/Index.h, the libclang API (main), https://raw.githubusercontent.com/llvm/llvm-project/main/clang/include/clang-c/Index.h, accessed 2026-12-31
10. IBM Enterprise COBOL for z/OS 6.4 Programming Guide, SC27-8714-03 (PDF), https://publibfp.dhe.ibm.com/epubs/pdf/igy6pg40.pdf, accessed 2026-12-31
11. Oracle Database 19c Development Guide, Using PL/Scope, https://docs.oracle.com/en/database/oracle/oracle-database/19/adfns/plscope.html, accessed 2026-12-31
12. Preprocessor Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Preprocessor-Options.html, accessed 2026-12-31
13. Clang command line argument reference - Clang, https://clang.llvm.org/docs/ClangCommandLineReference.html, accessed 2026-12-31
14. Preprocessor Output (The C Preprocessor), https://gcc.gnu.org/onlinedocs/cpp/Preprocessor-Output.html, accessed 2026-12-31
15. Overall Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Overall-Options.html, accessed 2026-12-31
16. clang - the Clang C, C++, and Objective-C compiler - Clang, https://clang.llvm.org/docs/CommandGuide/clang.html, accessed 2026-12-31
17. Developer Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Developer-Options.html, accessed 2026-12-31
18. GCC source, gcc/toplev.cc (master, GitHub mirror), https://raw.githubusercontent.com/gcc-mirror/gcc/master/gcc/toplev.cc, accessed 2026-12-31
19. Warning Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Warning-Options.html, accessed 2026-12-31
20. Diagnostic Message Formatting Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Diagnostic-Message-Formatting-Options.html, accessed 2026-12-31
21. Frequently Asked Questions (FAQ) - Clang, https://clang.llvm.org/docs/FAQ.html, accessed 2026-12-31
22. Libclang tutorial - Clang, https://clang.llvm.org/docs/LibClang.html, accessed 2026-12-31
23. 3.1. Debug Checks - Clang, https://clang.llvm.org/docs/analyzer/developer-docs/DebugChecks.html, accessed 2026-12-31
24. clangd documentation, The clangd index, https://clangd.llvm.org/design/indexing, accessed 2026-12-31
25. /sourceDependencies (Report source-level dependencies) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/sourcedependencies?view=msvc-170, accessed 2026-12-31
26. /showIncludes (List include files) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/showincludes-list-include-files?view=msvc-170, accessed 2026-12-31
27. /P (Preprocess to a File) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/p-preprocess-to-a-file?view=msvc-170, accessed 2026-12-31
28. /FA, /Fa (Listing file) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/fa-fa-listing-file?view=msvc-170, accessed 2026-12-31
29. /FR, /Fr (Name SBR file) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/fr-fr-create-dot-sbr-file?view=msvc-170, accessed 2026-12-31
30. /Zs (Syntax Check Only) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/zs-syntax-check-only?view=msvc-170, accessed 2026-12-31
31. Clang Compiler User’s Manual - Clang, https://clang.llvm.org/docs/UsersManual.html, accessed 2026-12-31
32. Clang Plugins - Clang, https://clang.llvm.org/docs/ClangPlugins.html, accessed 2026-12-31
33. clangd documentation, System headers, https://clangd.llvm.org/guides/system-headers, accessed 2026-12-31
34. jdk.compiler (Java SE 21 & JDK 21), https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/module-summary.html, accessed 2026-12-31
35. JavacTask (Java SE 21 & JDK 21), https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/JavacTask.html, accessed 2026-12-31
36. Trees (Java SE 21 & JDK 21), https://docs.oracle.com/en/java/javase/21/docs/api/jdk.compiler/com/sun/source/util/Trees.html, accessed 2026-12-31
37. The jdeps Command, https://docs.oracle.com/en/java/javase/21/docs/specs/man/jdeps.html, accessed 2026-12-31
38. The javap Command, https://docs.oracle.com/en/java/javase/21/docs/specs/man/javap.html, accessed 2026-12-31
39. The jdeprscan Command, https://docs.oracle.com/en/java/javase/21/docs/specs/man/jdeprscan.html, accessed 2026-12-31
40. java-callgraph README, https://raw.githubusercontent.com/gousiosg/java-callgraph/master/README.md, accessed 2026-12-31
41. SootUp README, https://raw.githubusercontent.com/soot-oss/SootUp/develop/README.md, accessed 2026-12-31
42. WALA README, https://raw.githubusercontent.com/wala/WALA/master/README.md, accessed 2026-12-31
43. Eclipse JDT documentation, Using the batch compiler, https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.user/tasks/task-using_batch_compiler.htm, accessed 2026-12-31
44. Processor (Java SE 21 & JDK 21), https://docs.oracle.com/en/java/javase/21/docs/api/java.compiler/javax/annotation/processing/Processor.html, accessed 2026-12-31
45. JDK 23 Release Notes, Important Changes, and Information, https://www.oracle.com/java/technologies/javase/23-relnote-issues.html, accessed 2026-12-31
46. Java Virtual Machine Specification SE 21, Chapter 4, https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html, accessed 2026-12-31
47. Java Language Specification SE 21, Chapter 13, https://docs.oracle.com/javase/specs/jls/se21/html/jls-13.html, accessed 2026-12-31
48. ast — Abstract syntax trees — Python 3.15.3 documentation, https://docs.python.org/3/library/ast.html, accessed 2026-12-31
49. symtable — Access to the compiler’s symbol tables — Python 3.15.3 documentation, https://docs.python.org/3/library/symtable.html, accessed 2026-12-31
50. pyclbr — Python module browser support — Python 3.15.3 documentation, https://docs.python.org/3/library/pyclbr.html, accessed 2026-12-31
51. modulefinder — Find modules used by a script — Python 3.15.3 documentation, https://docs.python.org/3/library/modulefinder.html, accessed 2026-12-31
52. CPython 3.14 source, Lib/modulefinder.py, https://raw.githubusercontent.com/python/cpython/3.14/Lib/modulefinder.py, accessed 2026-12-31
53. dis — Disassembler for Python bytecode — Python 3.15.3 documentation, https://docs.python.org/3/library/dis.html, accessed 2026-12-31
54. The mypy command line - mypy 2.5.0 documentation, https://mypy.readthedocs.io/en/stable/command_line.html, accessed 2026-12-31
55. Automatic stub generation (stubgen) - mypy 2.5.0 documentation, https://mypy.readthedocs.io/en/stable/stubgen.html, accessed 2026-12-31
56. Pyright documentation, Command-line, https://raw.githubusercontent.com/microsoft/pyright/main/docs/command-line.md, accessed 2026-12-31
57. Pyan README, https://raw.githubusercontent.com/Technologicat/pyan/master/README.md, accessed 2026-12-31
58. Extending and integrating mypy - mypy 2.5.0 documentation, https://mypy.readthedocs.io/en/stable/extending_mypy.html, accessed 2026-12-31
59. Pyright documentation, Differences from mypy, https://raw.githubusercontent.com/microsoft/pyright/main/docs/mypy-comparison.md, accessed 2026-12-31
60. Pyright documentation, Import resolution, https://raw.githubusercontent.com/microsoft/pyright/main/docs/import-resolution.md, accessed 2026-12-31
61. site — Site-specific configuration hook — Python 3.15.3 documentation, https://docs.python.org/3/library/site.html, accessed 2026-12-31
62. TypeScript wiki, Using the Compiler API, https://raw.githubusercontent.com/wiki/microsoft/TypeScript/Using-the-Compiler-API.md, accessed 2026-12-31
63. TypeScript: Documentation - Type Checking JavaScript Files, https://www.typescriptlang.org/docs/handbook/type-checking-javascript-files.html, accessed 2026-12-31
64. TypeScript: Documentation - tsc CLI Options, https://www.typescriptlang.org/docs/handbook/compiler-options.html, accessed 2026-12-31
65. Command-line API - Node.js v26.15.1 Documentation, https://nodejs.org/api/cli.html, accessed 2026-12-31
66. npm documentation, npm-ls, https://docs.npmjs.com/cli/v11/commands/npm-ls, accessed 2026-12-31
67. esbuild - API, https://esbuild.github.io/api/, accessed 2026-12-31
68. esbuild - Plugins, https://esbuild.github.io/plugins/, accessed 2026-12-31
69. Stats Data - webpack, https://webpack.js.org/api/stats/, accessed 2026-12-31
70. Getting Started - webpack, https://webpack.js.org/guides/getting-started/, accessed 2026-12-31
71. Configuration Files - ESLint - Pluggable JavaScript Linter, https://eslint.org/docs/latest/use/configure/configuration-files, accessed 2026-12-31
72. dependency-cruiser documentation, Command line interface, https://raw.githubusercontent.com/sverweij/dependency-cruiser/main/doc/cli.md, accessed 2026-12-31
73. Announcing TypeScript 7.0 - TypeScript, https://devblogs.microsoft.com/typescript/announcing-typescript-7-0/, accessed 2026-12-31
74. TypeScript: TSConfig Reference - Docs on every TSConfig option, https://www.typescriptlang.org/tsconfig/, accessed 2026-12-31
75. npm documentation, scripts, https://docs.npmjs.com/cli/v11/using-npm/scripts, accessed 2026-12-31
76. npm documentation, npm-ci, https://docs.npmjs.com/cli/v11/commands/npm-ci, accessed 2026-12-31
77. Options (LD), https://sourceware.org/binutils/docs/ld/Options.html, accessed 2026-12-31
78. /MAP (Generate Mapfile) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/map-generate-mapfile?view=msvc-170, accessed 2026-12-31
79. /VERBOSE (Print progress messages) (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/verbose-print-progress-messages?view=msvc-170, accessed 2026-12-31
80. nm (GNU Binary Utilities), https://sourceware.org/binutils/docs/binutils/nm.html, accessed 2026-12-31
81. readelf (GNU Binary Utilities), https://sourceware.org/binutils/docs/binutils/readelf.html, accessed 2026-12-31
82. objdump (GNU Binary Utilities), https://sourceware.org/binutils/docs/binutils/objdump.html, accessed 2026-12-31
83. llvm-readobj - LLVM Object Reader - LLVM, https://llvm.org/docs/CommandGuide/llvm-readobj.html, accessed 2026-12-31
84. DUMPBIN options (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/dumpbin-options?view=msvc-170, accessed 2026-12-31
85. /SYMBOLS (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/symbols?view=msvc-170, accessed 2026-12-31
86. /DEPENDENTS (Microsoft Learn), https://learn.microsoft.com/en-us/cpp/build/reference/dependents?view=msvc-170, accessed 2026-12-31
87. Debug Interface Access SDK - Visual Studio (Windows) (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/debugger/debug-interface-access/debug-interface-access-sdk?view=vs-2022, accessed 2026-12-31
88. CMAKE_EXPORT_COMPILE_COMMANDS — CMake 4.5.2 Documentation, https://cmake.org/cmake/help/latest/variable/CMAKE_EXPORT_COMPILE_COMMANDS.html, accessed 2026-12-31
89. execute_process — CMake 4.5.2 Documentation, https://cmake.org/cmake/help/latest/command/execute_process.html, accessed 2026-12-31
90. cmake-file-api(7) — CMake 4.5.2 Documentation, https://cmake.org/cmake/help/latest/manual/cmake-file-api.7.html, accessed 2026-12-31
91. cmake(1) — CMake 4.5.2 Documentation, https://cmake.org/cmake/help/latest/manual/cmake.1.html, accessed 2026-12-31
92. The Ninja build system, https://ninja-build.org/manual.html, accessed 2026-12-31
93. Meson documentation, IDE integration, https://mesonbuild.com/IDE-integration.html, accessed 2026-12-31
94. Action Graph Query (aquery) - Bazel Documentation, https://bazel.build/query/aquery, accessed 2026-12-31
95. GNU Make manual, source doc/make.texi (GitHub mirror), https://raw.githubusercontent.com/mirror/make/master/doc/make.texi, accessed 2026-12-31
96. Bear README, https://raw.githubusercontent.com/rizsotto/Bear/master/README.md, accessed 2026-12-31
97. dependency:tree – Apache Maven Dependency Plugin, https://maven.apache.org/plugins/maven-dependency-plugin/tree-mojo.html, accessed 2026-12-31
98. help:effective-pom – Apache Maven Help Plugin, https://maven.apache.org/plugins/maven-help-plugin/effective-pom-mojo.html, accessed 2026-12-31
99. Using Extensions – Maven, https://maven.apache.org/guides/mini/guide-using-extensions.html, accessed 2026-12-31
100. dependency:analyze – Apache Maven Dependency Plugin, https://maven.apache.org/plugins/maven-dependency-plugin/analyze-mojo.html, accessed 2026-12-31
101. Gradle User Manual, Build Lifecycle, https://docs.gradle.org/current/userguide/build_lifecycle.html, accessed 2026-12-31
102. Gradle User Manual, Command-Line Interface, https://docs.gradle.org/current/userguide/command_line_interface.html, accessed 2026-12-31
103. Gradle User Manual, Viewing Dependencies, https://docs.gradle.org/current/userguide/viewing_debugging_dependencies.html, accessed 2026-12-31
104. Gradle User Manual, Tooling API, https://docs.gradle.org/current/userguide/tooling_api.html, accessed 2026-12-31
105. MSBuild Command-Line Reference - MSBuild (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/msbuild/msbuild-command-line-reference?view=vs-2022, accessed 2026-12-31
106. How MSBuild builds projects - MSBuild (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/msbuild/build-process-overview?view=vs-2022, accessed 2026-12-31
107. Obtaining Build Logs with MSBuild - MSBuild (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/msbuild/obtaining-build-logs-with-msbuild?view=vs-2022, accessed 2026-12-31
108. Installation Report - pip documentation v26.3.1, https://pip.pypa.io/en/stable/reference/installation-report/, accessed 2026-12-31
109. pip install - pip documentation v26.3.1, https://pip.pypa.io/en/stable/cli/pip_install/, accessed 2026-12-31
110. Build System Interface - pip documentation v26.3.1, https://pip.pypa.io/en/stable/reference/build-system/, accessed 2026-12-31
111. PEP 517 – A build-system independent format for source trees - peps.python.org, https://peps.python.org/pep-0517/, accessed 2026-12-31
112. Code Gen Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Code-Gen-Options.html, accessed 2026-12-31
113. Debugging Options (Using the GNU Compiler Collection (GCC)), https://gcc.gnu.org/onlinedocs/gcc/Debugging-Options.html, accessed 2026-12-31
114. Maven Wrapper – Apache Maven Wrapper, https://maven.apache.org/tools/wrapper/, accessed 2026-12-31
115. Gradle User Manual, Gradle Wrapper, https://docs.gradle.org/current/userguide/gradle_wrapper.html, accessed 2026-12-31
116. IBM High Level Assembler Programmer's Guide, Version 1 Release 6, SC26-4941-06 (PDF), https://publibz.boulder.ibm.com/epubs/pdf/asmp1021.pdf, accessed 2026-12-31
117. IBM iSeries CL Commands Volume 12, V5R2, DSPPGMREF (PDF), https://public.dhe.ibm.com/systems/power/docs/systemi/v5r2/en_US/Vol12commands.pdf, accessed 2026-12-31
118. GnuCOBOL Manual, https://gnucobol.sourceforge.io/doc/gnucobol.html, accessed 2026-12-31
119. VSI C User Manual — VMS Software, Inc., https://docs.vmssoftware.com/vsi-c-user-s-guide-for-openvms-systems/, accessed 2026-12-31
120. Interoperability Options (The GNU Fortran Compiler), https://gcc.gnu.org/onlinedocs/gfortran/Interoperability-Options.html, accessed 2026-12-31
121. ctags — Universal Ctags 0.3.0 documentation, https://docs.ctags.io/en/latest/man/ctags.1.html, accessed 2026-12-31
122. ctags-json-output — Universal Ctags 0.3.0 documentation, https://docs.ctags.io/en/latest/man/ctags-json-output.5.html, accessed 2026-12-31
123. Option files — Universal Ctags 0.3.0 documentation, https://docs.ctags.io/en/latest/option-file.html, accessed 2026-12-31
124. cscope(1) — cscope — Debian bookworm — Debian Manpages, https://manpages.debian.org/bookworm/cscope/cscope.1.en.html, accessed 2026-12-31
125. srcML, About, https://www.srcml.org/about.html, accessed 2026-12-31
126. Introduction - Tree-sitter, https://tree-sitter.github.io/tree-sitter/, accessed 2026-12-31
127. SCIP README, https://raw.githubusercontent.com/sourcegraph/scip/main/README.md, accessed 2026-12-31
128. SCIP CLI reference, https://raw.githubusercontent.com/sourcegraph/scip/main/docs/CLI.md, accessed 2026-12-31
129. SCIP schema, scip.proto, https://raw.githubusercontent.com/sourcegraph/scip/main/scip.proto, accessed 2026-12-31
130. scip-clang README, https://raw.githubusercontent.com/sourcegraph/scip-clang/main/README.md, accessed 2026-12-31
131. scip-java documentation, Getting started, https://raw.githubusercontent.com/sourcegraph/scip-java/main/docs/getting-started.md, accessed 2026-12-31
132. scip-python README, https://raw.githubusercontent.com/sourcegraph/scip-python/scip/README.md, accessed 2026-12-31
133. scip-typescript README, https://raw.githubusercontent.com/sourcegraph/scip-typescript/main/README.md, accessed 2026-12-31
134. LSIF Specification 0.6.0, https://microsoft.github.io/language-server-protocol/specifications/lsif/0.6.0/specification/, accessed 2026-12-31
135. Language Server Protocol Specification 3.17, https://microsoft.github.io/language-server-protocol/specifications/lsp/3.17/specification/, accessed 2026-12-31
136. Frontends - Joern Documentation, https://docs.joern.io/frontends/, accessed 2026-12-31
137. GitHub CodeQL Terms and Conditions (LICENSE.md of codeql-cli-binaries), https://raw.githubusercontent.com/github/codeql-cli-binaries/main/LICENSE.md, accessed 2026-12-31
138. CodeQL code scanning for compiled languages - GitHub Docs, https://docs.github.com/en/code-security/code-scanning/creating-an-advanced-setup-for-code-scanning/codeql-code-scanning-for-compiled-languages, accessed 2026-12-31
139. CodeQL build options and steps for compiled languages - GitHub Docs, https://docs.github.com/en/code-security/reference/code-scanning/codeql/codeql-build-options-and-steps-for-compiled-languages, accessed 2026-12-31
140. Build Scripts - The Cargo Book, https://doc.rust-lang.org/cargo/reference/build-scripts.html, accessed 2026-12-31
141. Procedural macros - The Rust Reference, https://doc.rust-lang.org/reference/procedural-macros.html, accessed 2026-12-31
142. cargo metadata - The Cargo Book, https://doc.rust-lang.org/cargo/commands/cargo-metadata.html, accessed 2026-12-31
143. Use property functions to call .NET methods - MSBuild (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/msbuild/property-functions?view=vs-2022, accessed 2026-12-31
144. Create MSBuild inline tasks - MSBuild (Microsoft Learn), https://learn.microsoft.com/en-us/visualstudio/msbuild/msbuild-inline-tasks?view=vs-2022, accessed 2026-12-31

## History

- 2026-12-31T22:09:59.722981060Z r1 agent:researcher create content — created
- 2026-12-31T22:17:22.332202234Z r2 agent:researcher item add content — sources item 1
- 2026-12-31T22:17:23.601178739Z r3 agent:researcher item add content — sources item 2
- 2026-12-31T22:17:24.872638249Z r4 agent:researcher item add content — sources item 3
- 2026-12-31T22:17:26.145550841Z r5 agent:researcher item add content — sources item 4
- 2026-12-31T22:17:27.393409734Z r6 agent:researcher item add content — sources item 5
- 2026-12-31T22:17:28.648751829Z r7 agent:researcher item add content — sources item 6
- 2026-12-31T22:17:29.943461493Z r8 agent:researcher item add content — sources item 7
- 2026-12-31T22:17:31.237841797Z r9 agent:researcher item add content — sources item 8
- 2026-12-31T22:17:32.542102357Z r10 agent:researcher item add content — sources item 9
- 2026-12-31T22:17:33.836465642Z r11 agent:researcher item add content — sources item 10
- 2026-12-31T22:17:35.146954972Z r12 agent:researcher item add content — sources item 11
- 2026-12-31T22:17:36.452491151Z r13 agent:researcher item add content — sources item 12
- 2026-12-31T22:17:37.717585574Z r14 agent:researcher item add content — sources item 13
- 2026-12-31T22:17:39.041436804Z r15 agent:researcher item add content — sources item 14
- 2026-12-31T22:17:40.317128473Z r16 agent:researcher item add content — sources item 15
- 2026-12-31T22:17:41.644492662Z r17 agent:researcher item add content — sources item 16
- 2026-12-31T22:17:42.946610280Z r18 agent:researcher item add content — sources item 17
- 2026-12-31T22:17:44.227724470Z r19 agent:researcher item add content — sources item 18
- 2026-12-31T22:17:45.485177326Z r20 agent:researcher item add content — sources item 19
- 2026-12-31T22:17:46.816229547Z r21 agent:researcher item add content — sources item 20
- 2026-12-31T22:17:48.098869650Z r22 agent:researcher item add content — sources item 21
- 2026-12-31T22:17:49.438902139Z r23 agent:researcher item add content — sources item 22
- 2026-12-31T22:17:50.752648409Z r24 agent:researcher item add content — sources item 23
- 2026-12-31T22:17:52.074319363Z r25 agent:researcher item add content — sources item 24
- 2026-12-31T22:17:53.410706533Z r26 agent:researcher item add content — sources item 25
- 2026-12-31T22:17:54.707651683Z r27 agent:researcher item add content — sources item 26
- 2026-12-31T22:17:56.008781596Z r28 agent:researcher item add content — sources item 27
- 2026-12-31T22:17:57.303465915Z r29 agent:researcher item add content — sources item 28
- 2026-12-31T22:17:58.630305410Z r30 agent:researcher item add content — sources item 29
- 2026-12-31T22:17:59.967858271Z r31 agent:researcher item add content — sources item 30
- 2026-12-31T22:18:01.285839850Z r32 agent:researcher item add content — sources item 31
- 2026-12-31T22:18:02.598797684Z r33 agent:researcher item add content — sources item 32
- 2026-12-31T22:18:03.880869598Z r34 agent:researcher item add content — sources item 33
- 2026-12-31T22:18:05.202342940Z r35 agent:researcher item add content — sources item 34
- 2026-12-31T22:18:06.557881366Z r36 agent:researcher item add content — sources item 35
- 2026-12-31T22:18:07.901606517Z r37 agent:researcher item add content — sources item 36
- 2026-12-31T22:18:09.213320138Z r38 agent:researcher item add content — sources item 37
- 2026-12-31T22:18:10.498485204Z r39 agent:researcher item add content — sources item 38
- 2026-12-31T22:18:11.781945298Z r40 agent:researcher item add content — sources item 39
- 2026-12-31T22:18:13.085898823Z r41 agent:researcher item add content — sources item 40
- 2026-12-31T22:18:14.421808972Z r42 agent:researcher item add content — sources item 41
- 2026-12-31T22:18:15.804928488Z r43 agent:researcher item add content — sources item 42
- 2026-12-31T22:18:17.154048641Z r44 agent:researcher item add content — sources item 43
- 2026-12-31T22:18:18.486219710Z r45 agent:researcher item add content — sources item 44
- 2026-12-31T22:18:19.847178369Z r46 agent:researcher item add content — sources item 45
- 2026-12-31T22:18:21.152139836Z r47 agent:researcher item add content — sources item 46
- 2026-12-31T22:18:22.457967107Z r48 agent:researcher item add content — sources item 47
- 2026-12-31T22:18:23.755339320Z r49 agent:researcher item add content — sources item 48
- 2026-12-31T22:18:25.077543498Z r50 agent:researcher item add content — sources item 49
- 2026-12-31T22:18:26.403385885Z r51 agent:researcher item add content — sources item 50
- 2026-12-31T22:18:27.763221729Z r52 agent:researcher item add content — sources item 51
- 2026-12-31T22:18:29.099770809Z r53 agent:researcher item add content — sources item 52
- 2026-12-31T22:18:30.415705158Z r54 agent:researcher item add content — sources item 53
- 2026-12-31T22:18:31.735644715Z r55 agent:researcher item add content — sources item 54
- 2026-12-31T22:18:33.116080131Z r56 agent:researcher item add content — sources item 55
- 2026-12-31T22:18:34.449514990Z r57 agent:researcher item add content — sources item 56
- 2026-12-31T22:18:35.774593438Z r58 agent:researcher item add content — sources item 57
- 2026-12-31T22:18:37.102709504Z r59 agent:researcher item add content — sources item 58
- 2026-12-31T22:18:38.402151013Z r60 agent:researcher item add content — sources item 59
- 2026-12-31T22:18:39.725685822Z r61 agent:researcher item add content — sources item 60
- 2026-12-31T22:18:41.021081035Z r62 agent:researcher item add content — sources item 61
- 2026-12-31T22:18:42.362827234Z r63 agent:researcher item add content — sources item 62
- 2026-12-31T22:18:43.726419088Z r64 agent:researcher item add content — sources item 63
- 2026-12-31T22:18:45.044102269Z r65 agent:researcher item add content — sources item 64
- 2026-12-31T22:18:46.351529598Z r66 agent:researcher item add content — sources item 65
- 2026-12-31T22:18:47.685012930Z r67 agent:researcher item add content — sources item 66
- 2026-12-31T22:18:49.037428550Z r68 agent:researcher item add content — sources item 67
- 2026-12-31T22:18:50.415388306Z r69 agent:researcher item add content — sources item 68
- 2026-12-31T22:18:51.762849300Z r70 agent:researcher item add content — sources item 69
- 2026-12-31T22:18:53.089726986Z r71 agent:researcher item add content — sources item 70
- 2026-12-31T22:18:54.442630697Z r72 agent:researcher item add content — sources item 71
- 2026-12-31T22:18:55.807451127Z r73 agent:researcher item add content — sources item 72
- 2026-12-31T22:18:57.162545371Z r74 agent:researcher item add content — sources item 73
- 2026-12-31T22:18:58.520642473Z r75 agent:researcher item add content — sources item 74
- 2026-12-31T22:18:59.849384867Z r76 agent:researcher item add content — sources item 75
- 2026-12-31T22:19:01.203459193Z r77 agent:researcher item add content — sources item 76
- 2026-12-31T22:19:02.589616316Z r78 agent:researcher item add content — sources item 77
- 2026-12-31T22:19:03.950136449Z r79 agent:researcher item add content — sources item 78
- 2026-12-31T22:19:05.282499800Z r80 agent:researcher item add content — sources item 79
- 2026-12-31T22:19:06.642747970Z r81 agent:researcher item add content — sources item 80
- 2026-12-31T22:19:08.008585069Z r82 agent:researcher item add content — sources item 81
- 2026-12-31T22:19:09.377339620Z r83 agent:researcher item add content — sources item 82
- 2026-12-31T22:19:10.715871554Z r84 agent:researcher item add content — sources item 83
- 2026-12-31T22:19:12.013580194Z r85 agent:researcher item add content — sources item 84
- 2026-12-31T22:19:13.317208671Z r86 agent:researcher item add content — sources item 85
- 2026-12-31T22:19:14.633688109Z r87 agent:researcher item add content — sources item 86
- 2026-12-31T22:19:15.964667173Z r88 agent:researcher item add content — sources item 87
- 2026-12-31T22:19:17.296607597Z r89 agent:researcher item add content — sources item 88
- 2026-12-31T22:19:18.674248476Z r90 agent:researcher item add content — sources item 89
- 2026-12-31T22:19:20.038384577Z r91 agent:researcher item add content — sources item 90
- 2026-12-31T22:19:21.373920318Z r92 agent:researcher item add content — sources item 91
- 2026-12-31T22:19:22.745471727Z r93 agent:researcher item add content — sources item 92
- 2026-12-31T22:19:24.084947981Z r94 agent:researcher item add content — sources item 93
- 2026-12-31T22:19:25.419371433Z r95 agent:researcher item add content — sources item 94
- 2026-12-31T22:19:26.783643519Z r96 agent:researcher item add content — sources item 95
- 2026-12-31T22:19:28.126926313Z r97 agent:researcher item add content — sources item 96
- 2026-12-31T22:19:29.474162928Z r98 agent:researcher item add content — sources item 97
- 2026-12-31T22:19:30.812006371Z r99 agent:researcher item add content — sources item 98
- 2026-12-31T22:19:32.173734417Z r100 agent:researcher item add content — sources item 99
- 2026-12-31T22:19:33.510865340Z r101 agent:researcher item add content — sources item 100
- 2026-12-31T22:19:34.877937880Z r102 agent:researcher item add content — sources item 101
- 2026-12-31T22:19:36.289820602Z r103 agent:researcher item add content — sources item 102
- 2026-12-31T22:19:37.675266757Z r104 agent:researcher item add content — sources item 103
- 2026-12-31T22:19:39.032764661Z r105 agent:researcher item add content — sources item 104
- 2026-12-31T22:19:40.370637475Z r106 agent:researcher item add content — sources item 105
- 2026-12-31T22:19:41.724928416Z r107 agent:researcher item add content — sources item 106
- 2026-12-31T22:19:43.065033947Z r108 agent:researcher item add content — sources item 107
- 2026-12-31T22:19:44.481531827Z r109 agent:researcher item add content — sources item 108
- 2026-12-31T22:19:45.849199913Z r110 agent:researcher item add content — sources item 109
- 2026-12-31T22:19:47.202727718Z r111 agent:researcher item add content — sources item 110
- 2026-12-31T22:19:48.576020039Z r112 agent:researcher item add content — sources item 111
- 2026-12-31T22:19:49.924263030Z r113 agent:researcher item add content — sources item 112
- 2026-12-31T22:19:51.313687856Z r114 agent:researcher item add content — sources item 113
- 2026-12-31T22:19:52.710148075Z r115 agent:researcher item add content — sources item 114
- 2026-12-31T22:19:54.044128394Z r116 agent:researcher item add content — sources item 115
- 2026-12-31T22:19:55.429049414Z r117 agent:researcher item add content — sources item 116
- 2026-12-31T22:19:56.786610253Z r118 agent:researcher item add content — sources item 117
- 2026-12-31T22:19:58.129566886Z r119 agent:researcher item add content — sources item 118
- 2026-12-31T22:19:59.515988966Z r120 agent:researcher item add content — sources item 119
- 2026-12-31T22:20:00.927802445Z r121 agent:researcher item add content — sources item 120
- 2026-12-31T22:20:02.281644540Z r122 agent:researcher item add content — sources item 121
- 2026-12-31T22:20:03.669170642Z r123 agent:researcher item add content — sources item 122
- 2026-12-31T22:20:05.094275047Z r124 agent:researcher item add content — sources item 123
- 2026-12-31T22:20:06.489340402Z r125 agent:researcher item add content — sources item 124
- 2026-12-31T22:20:07.878980915Z r126 agent:researcher item add content — sources item 125
- 2026-12-31T22:20:09.232066993Z r127 agent:researcher item add content — sources item 126
- 2026-12-31T22:20:10.596349702Z r128 agent:researcher item add content — sources item 127
- 2026-12-31T22:20:11.945478278Z r129 agent:researcher item add content — sources item 128
- 2026-12-31T22:20:13.340429783Z r130 agent:researcher item add content — sources item 129
- 2026-12-31T22:20:14.710227364Z r131 agent:researcher item add content — sources item 130
- 2026-12-31T22:20:16.101906886Z r132 agent:researcher item add content — sources item 131
- 2026-12-31T22:20:17.450747159Z r133 agent:researcher item add content — sources item 132
- 2026-12-31T22:20:18.824987112Z r134 agent:researcher item add content — sources item 133
- 2026-12-31T22:20:20.237929739Z r135 agent:researcher item add content — sources item 134
- 2026-12-31T22:20:21.696465018Z r136 agent:researcher item add content — sources item 135
- 2026-12-31T22:20:23.096270815Z r137 agent:researcher item add content — sources item 136
- 2026-12-31T22:20:24.564802163Z r138 agent:researcher item add content — sources item 137
- 2026-12-31T22:20:25.921863069Z r139 agent:researcher item add content — sources item 138
- 2026-12-31T22:20:27.296107569Z r140 agent:researcher item add content — sources item 139
- 2026-12-31T22:20:28.756832684Z r141 agent:researcher item add content — sources item 140
- 2026-12-31T22:20:30.137757121Z r142 agent:researcher item add content — sources item 141
- 2026-12-31T22:20:31.542654759Z r143 agent:researcher item add content — sources item 142
- 2026-12-31T22:20:32.948498200Z r144 agent:researcher item add content — sources item 143
- 2026-12-31T22:20:34.353817723Z r145 agent:researcher item add content — sources item 144
- 2026-12-31T22:20:54.754471526Z r146 agent:researcher revise content — revised
- 2026-12-31T22:21:11.711894033Z r147 agent:researcher revise content — revised
- 2026-12-31T22:21:13.237673262Z r148 agent:researcher [draft → review] submit lifecycle — submitted
- 2026-12-31T22:26:55.759115581Z r149 human:brunko [review → approved] approve lifecycle — approved
