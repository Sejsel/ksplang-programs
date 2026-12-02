# Advent of Code 2026 in ksplang

Solutions to [Advent of Code 2026](https://adventofcode.com/2026/) written in
the [ksplang](https://esolangs.org/wiki/Ksplang) programming language.

## Rules
The rules of the game:

- create a ksplang program without access to the input (no solving during ksplang gen)
    - the program should support any valid inputs of any size
      - reasonable 32-bit-ish size, at least
      - basically no cheating with static size arrays etc.
- run a ksplang interpreter with this program, optionally in text mode
- output is submitted directly with no post-processing
- no LLMs (would be no fun)

Other than that, anything goes. Code can be generated, it can be translated from other languages, anything really.

## Progress
We have multiple interpreters:
- [reference interpreter](https://github.com/ksp/ksplang) - the original implementation (in Rust)
- [KsplangJIT](https://github.com/exyi/ksplang/) - an interpreter with an experimental tracing JIT (also in Rust, it's a fork)

### Progress table

> [!NOTE]
> I need to update my KsplangJIT, expect changes.

| Program | Instructions | ksplang | KsplangJIT | KsplangJIT no tracing |
| --- | ---: | ---: | ---: | ---: |
| Day 1 - part 1 | [4055](/aoc26/ksplang/1-1.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt)) | 4294.00 ms | 311.67 ms | 286.67 ms |
| Day 1 - part 2 | [4178](/aoc26/ksplang/1-2.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt)) | 4323.00 ms | 313.00 ms | 283.00 ms |

## Journal

After not finishing all tasks [last year](../aoc25), or the [year before](../aoc24) because of not having enough time,
surely this year will go better. I believe. And then I will return and do the previous years. Surely. Nothing can go
wrong with this plan, right?

### Day 1

Well, did not have much time for solving it today. Starting great. But hey, finished at least something before the next task came out.

Decided to keep it simple for now, just using my "stdlib" and loops, nothing fancier yet.
