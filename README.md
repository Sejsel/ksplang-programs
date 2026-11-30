# ksplang programs

This is a collection of various programs written in [ksplang](https://esolangs.org/wiki/ksplang).
Or rather, the programs used to generate ksplang programs. And programs used to generate programs used to generate ksplang programs.
It's written mainly in Kotlin, it has pretty nice DSLs for this.

> [!TIP]
> Figuring out how to use ksplang is actually an exceptionally nice puzzle and I would recommend you read none
> of the code in this repository before you try to solve [first tasks](https://github.com/ksp/ksplang/blob/master/ksplang_en.md#tasks)
> such as adding a zero to the stack yourself. It's a fun challenge.
> 
> It can then be expanded into building better and better tooling for yourself
> to write more complex programs, like I have done here.

> [!NOTE]
> No LLMs used here (except for the debugger ui). It would be no fun.

## Table of contents
... or rather a bullet list of contents, really.

- [Advent of Code 2026](aoc26/) - **NEW:** solutions to Advent of Code 2026
- [Advent of Code 2025](aoc25/) - solutions to Advent of Code 2025 (7/12 days)
- [Advent of Code 2024](aoc24/) - solutions to Advent of Code 2024 (8.5/24 days)
- [wasm2ksplang](/wasm2ksplang) - a full-blown WASM → ksplang translation; can run the Rust ksplang interpreter in ksplang
- [gen](/gen) - the ksplang "preprocessor" (Kotlin DSL to generate ksplang code)
- [bruteforce](/bruteforce) - tools for finding shorter/optimal ksplang sequences (pushes of constants...)
- [verification](/verification) - a Rust tool for verifying results of bruteforcing
- [interpreter](/interpreter) - a Kotlin interpreter of ksplang (for testing, mainly); use the [reference interpreter](https://github.com/ksp/ksplang) or [ksplangJIT](https://github.com/exyi/ksplangjit) instead
- [annotools](/annotools) - CLI for various debugging/browsing of annotated ksplang programs
- [debugger](/debugger) - Backend (http server) for a ksplang debugger
- [debugger-ui](/debugger-ui) - Frontend (react) for a ksplang debugger
- [README.md](README.md) - readme for... wait, you are reading it right now!

## WebAssembly (WASM) runtime

Yep, you read that right. There is a lib here that can take a wasm binary, translate its functions to a
ksplang program, and get output from it. [See more](wasm2ksplang/README.md).

Yes, it can be used to run the Rust ksplang interpreter in ksplang. 

## Generator

The core of everything here is the gen module. It contains DSLs to define high-level programs, a builder
which translates these programs into real ksplang, and a standard library of sorts.

The builder and standard library do try to optimize programs to be short when possible, generally fewer
instructions = better (although not necessarily faster in practice).

## Advent of Code 2025

In 2025, I am trying again to do all of Advent of Code. You can see the current progress [here](aoc25/README.md).

## Advent of Code 2024
In 2024, I tried to solve Advent of Code tasks using ksplang. Rules are simple: the input is passed to a ksplang
program (possibly translated from text; `--text-input` in the interpreter), other than that anything goes.

Got to day 9, making improvements to the tooling along the way, then kinda ran out of time,
it would have been possible to continue, I might get back to it at some point. [See more](aoc24/README.md).

