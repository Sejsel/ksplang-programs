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

| Program | Instructions | ksplang | KsplangJIT 565e8cc | KsplangJIT 565e8cc no tracing |
| --- | ---: | ---: | ---: | ---: |
| Day 1 - part 1 | [4055](/aoc26/ksplang/1-1.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt)) | 4145.33 ms | 290.67 ms | 270.33 ms |
| Day 1 - part 2 | [4178](/aoc26/ksplang/1-2.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt)) | 4238.67 ms | 300.33 ms | 268.67 ms |
| Day 2 - part 1 | [11560](/aoc26/ksplang/2-1.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day2.kt)) | 52.00 ms | 72.67 ms | 64.33 ms |
| Day 2 - part 2 | [7935](/aoc26/ksplang/2-2.ksplang) ([gen](/aoc26/src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day2.kt)) | 45.00 ms | 74.67 ms | 71.67 ms |

## Journal

After not finishing all tasks [last year](../aoc25), or the [year before](../aoc24) because of not having enough time,
surely this year will go better. I believe. And then I will return and do the previous years. Surely. Nothing can go
wrong with this plan, right?

### Day 1

Well, did not have much time for solving it today. Starting great. But hey, finished at least something before the next task came out.

Decided to keep it simple for now, just using my "stdlib" and loops, nothing fancier yet.

### Day 2

Still fairly simple. Went for some very inefficient code (multiple traversals, ...) and yet this is super fast to finish, the input is short. At least I got to extend the stdlib with a nice replace function on slices.

Unusual part 2 which seemed much simpler than part 1.

I think tomorrow will be the time to break out the auto stack tracking mode again.