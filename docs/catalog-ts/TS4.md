# TypeScript test catalog: TS4: promises, async functions, the event loop, try and catch

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-Y01 · The script runs first; a promise callback and a timer wait

```case
id: TC-Y01
level: TS4
kind: run
differential: yes
stdout: "A\nB\nmicro\ntimer\n"
```

```ts
console.log("A");
setTimeout(() => console.log("timer"), 0);
Promise.resolve().then(() => console.log("micro"));
console.log("B");
```

```checks
steps : 17
count event=Async : 6
max-depth : 1
outcome : Normal
```

### TC-Y02 · An async function runs until its first await; the caller goes on

```case
id: TC-Y02
level: TS4
kind: run
differential: yes
stdout: "start\nafter call\nmiddle\nend\n"
```

```ts
function sleep(ms: number): Promise<void> {
  return new Promise<void>(resolve => setTimeout(resolve, ms));
}
async function main(): Promise<void> {
  console.log("start");
  await sleep(10);
  console.log("middle");
  await sleep(10);
  console.log("end");
}
main();
console.log("after call");
```

```checks
steps : 32
count event=Async : 15
max-depth : 4
outcome : Normal
```

### TC-Y03 · await gives the value of a fulfilled promise

```case
id: TC-Y03
level: TS4
kind: run
differential: yes
stdout: "4 8\n"
```

```ts
async function double(n: number): Promise<number> {
  return n * 2;
}
async function run(): Promise<void> {
  const a = await double(2);
  const b = await double(a);
  console.log(a, b);
}
run();
```

```checks
steps : 23
count event=Async : 11
max-depth : 3
outcome : Normal
```

### TC-Y04 · await takes one turn of the microtask queue

```case
id: TC-Y04
level: TS4
kind: run
differential: yes
stdout: "one start\nsync end\none after await\nthen 1\nthen 2\nthen 3\n"
```

```ts
async function one(): Promise<void> {
  console.log("one start");
  await null;
  console.log("one after await");
}
one();
Promise.resolve().then(() => console.log("then 1")).then(() => console.log("then 2")).then(() => console.log("then 3"));
console.log("sync end");
```

```checks
steps : 34
count event=Async : 15
max-depth : 2
outcome : Normal
```

### TC-Y05 · Returning a promise from an async function costs extra turns

```case
id: TC-Y05
level: TS4
kind: run
differential: yes
stdout: "a\nb\nouter 1\nc\nd\n"
```

```ts
async function inner(): Promise<number> { return 1; }
async function outer(): Promise<number> { return inner(); }
outer().then(v => console.log("outer", v));
Promise.resolve().then(() => console.log("a")).then(() => console.log("b")).then(() => console.log("c")).then(() => console.log("d"));
```

```checks
steps : 48
count event=Async : 22
max-depth : 3
outcome : Normal
```

### TC-Y06 · Resolving with a promise follows it two turns later

```case
id: TC-Y06
level: TS4
kind: run
differential: yes
stdout: "t1\nt2\np 7\nt3\nt4\n"
```

```ts
const p = new Promise<number>(resolve => resolve(Promise.resolve(7)));
p.then(v => console.log("p", v));
Promise.resolve().then(() => console.log("t1")).then(() => console.log("t2")).then(() => console.log("t3")).then(() => console.log("t4"));
```

```checks
steps : 47
count event=Async : 22
max-depth : 2
outcome : Normal
```

### TC-Y07 · then, catch and finally pass the result along

```case
id: TC-Y07
level: TS4
kind: run
differential: yes
stdout: "caught nope\ndone\n"
```

```ts
function fail(): Promise<number> {
  return new Promise<number>((_, reject) => reject(new Error("nope")));
}
fail().then(v => console.log("ok", v)).catch(e => console.log("caught", e.message)).finally(() => console.log("done"));
```

```checks
steps : 33
count event=Async : 18
max-depth : 3
outcome : Normal
```

### TC-Y08 · try and catch around an await that rejects

```case
id: TC-Y08
level: TS4
kind: run
differential: yes
stdout: "caught boom\ncleanup\n"
```

```ts
async function risky(): Promise<number> {
  throw new Error("boom");
}
async function main(): Promise<void> {
  try {
    const v = await risky();
    console.log("never", v);
  } catch (e: any) {
    console.log("caught", e.message);
  } finally {
    console.log("cleanup");
  }
}
main();
```

```checks
steps : 18
count event=Async : 6
max-depth : 3
outcome : Normal
```

### TC-Y09 · Timers run in the order of their delays, then in the order they were set

```case
id: TC-Y09
level: TS4
kind: run
differential: yes
stdout: "sync\nt0\nt10\nt10b\nt100\n"
```

```ts
setTimeout(() => console.log("t100"), 100);
setTimeout(() => console.log("t10"), 10);
setTimeout(() => console.log("t10b"), 10);
setTimeout(() => console.log("t0"), 0);
console.log("sync");
```

```checks
steps : 24
count event=Async : 8
max-depth : 1
outcome : Normal
```

### TC-Y10 · Microtasks run after each timer callback, before the next timer

```case
id: TC-Y10
level: TS4
kind: run
differential: yes
stdout: "timer 1\nmicro in timer 1\ntimer 2\n"
```

```ts
setTimeout(() => {
  console.log("timer 1");
  Promise.resolve().then(() => console.log("micro in timer 1"));
}, 0);
setTimeout(() => console.log("timer 2"), 0);
```

```checks
steps : 20
count event=Async : 8
max-depth : 1
outcome : Normal
```

### TC-Y11 · clearTimeout takes a timer out of the queue

```case
id: TC-Y11
level: TS4
kind: run
differential: yes
stdout: "yes\n"
```

```ts
const t = setTimeout(() => console.log("never"), 10);
clearTimeout(t);
setTimeout(() => console.log("yes"), 20);
```

```checks
steps : 11
count event=Async : 3
max-depth : 1
outcome : Normal
```

### TC-Y12 · Promise.all waits for every promise

```case
id: TC-Y12
level: TS4
kind: run
differential: yes
stdout: "a,b,c\n"
```

```ts
const delay = (ms: number, v: string): Promise<string> => new Promise<string>(r => setTimeout(() => r(v), ms));
Promise.all([delay(30, "a"), delay(10, "b"), "c"]).then(vs => console.log(vs.join(",")));
```

```checks
steps : 36
count event=Async : 16
max-depth : 3
outcome : Normal
```

### TC-Y13 · Promise.race takes the first one to settle

```case
id: TC-Y13
level: TS4
kind: run
differential: yes
stdout: "fast\n"
```

```ts
const delay = (ms: number, v: string): Promise<string> => new Promise<string>(r => setTimeout(() => r(v), ms));
Promise.race([delay(30, "slow"), delay(10, "fast")]).then(v => console.log(v));
```

```checks
steps : 34
count event=Async : 14
max-depth : 3
outcome : Normal
```

### TC-Y14 · Promise.allSettled never rejects

```case
id: TC-Y14
level: TS4
kind: run
differential: yes
stdout: "ok 1\nfail x\n"
```

```ts
Promise.allSettled([Promise.resolve(1), Promise.reject(new Error("x"))]).then(rs => {
  for (const r of rs) {
    if (r.status === "fulfilled") console.log("ok", r.value);
    else console.log("fail", r.reason.message);
  }
});
```

```checks
steps : 25
count event=Async : 10
max-depth : 1
outcome : Normal
```

### TC-Y15 · A rejected promise nobody handles ends the program

```case
id: TC-Y15
level: TS4
kind: run
differential: yes
stdout: "sync done\n"
```

```ts
async function main(): Promise<void> {
  throw new Error("unhandled boom");
}
main();
console.log("sync done");
```

```checks
steps : 8
count event=Async : 1
max-depth : 2
outcome : Uncaught Error "unhandled boom"
```

### TC-Y16 · An error thrown in a timer callback ends the program

```case
id: TC-Y16
level: TS4
kind: run
differential: yes
stdout: "before\n"
```

```ts
setTimeout(() => { throw new RangeError("late"); }, 5);
console.log("before");
```

```checks
steps : 9
count event=Async : 2
max-depth : 1
outcome : Uncaught RangeError "late"
```

### TC-Y17 · finally takes extra turns before the result goes on

```case
id: TC-Y17
level: TS4
kind: run
differential: yes
stdout: "fin\na\nb\nc\nv 1\n"
```

```ts
Promise.resolve(1).finally(() => console.log("fin")).then(v => console.log("v", v));
Promise.resolve().then(() => console.log("a")).then(() => console.log("b")).then(() => console.log("c"));
```

```checks
steps : 46
count event=Async : 25
max-depth : 1
outcome : Normal
```

### TC-Y18 · await in a loop

```case
id: TC-Y18
level: TS4
kind: run
differential: yes
stdout: "1 10\n2 30\n3 60\n"
```

```ts
async function main(): Promise<void> {
  let total = 0;
  for (let i = 1; i <= 3; i++) {
    total += await Promise.resolve(i * 10);
    console.log(i, total);
  }
}
main();
```

```checks
steps : 36
count event=Async : 16
max-depth : 2
outcome : Normal
```

### TC-Y19 · queueMicrotask and promise callbacks share one queue

```case
id: TC-Y19
level: TS4
kind: run
differential: yes
stdout: "sync\nm1\np1\nm2\n"
```

```ts
queueMicrotask(() => console.log("m1"));
Promise.resolve().then(() => console.log("p1"));
queueMicrotask(() => console.log("m2"));
console.log("sync");
```

```checks
steps : 21
count event=Async : 8
max-depth : 1
outcome : Normal
```

### TC-Y20 · try, catch and finally in a loop

```case
id: TC-Y20
level: TS4
kind: run
differential: yes
stdout: "3\nfinally 3\nerror\nfinally 0\n"
```

```ts
function parse(s: string): number {
  if (s === "") throw new Error("empty");
  return s.length;
}
for (const s of ["abc", ""]) {
  try {
    console.log(parse(s));
  } catch (e: unknown) {
    console.log("error");
  } finally {
    console.log("finally", s.length);
  }
}
```

```checks
steps : 21
count event=Async : 0
max-depth : 2
outcome : Normal
```

### TC-Y21 · throw e sends a caught error on

```case
id: TC-Y21
level: TS4
kind: run
differential: yes
stdout: "a caught\nouter TypeError inner\n"
```

```ts
function a(): void {
  try {
    throw new TypeError("inner");
  } catch (e: unknown) {
    console.log("a caught");
    throw e;
  }
}
try { a(); } catch (e: any) { console.log("outer", e.name, e.message); }
```

```checks
steps : 10
count event=Async : 0
max-depth : 2
outcome : Normal
```

### TC-Y22 · An async function that is waited for in a chain

```case
id: TC-Y22
level: TS4
kind: run
differential: yes
stdout: "sync\nabc\n"
```

```ts
async function a(): Promise<string> { return "a"; }
async function b(): Promise<string> { const x = await a(); return x + "b"; }
async function c(): Promise<string> { const x = await b(); return x + "c"; }
c().then(v => console.log(v));
console.log("sync");
```

```checks
steps : 30
count event=Async : 14
max-depth : 4
outcome : Normal
```

### TC-Y23 · Three workers sleeping for different times

```case
id: TC-Y23
level: TS4
kind: run
differential: yes
stdout: "a start\nb start\nc start\nb done\nc done\na done\n"
```

```ts
const sleep = (ms: number): Promise<void> => new Promise<void>(r => setTimeout(r, ms));
async function worker(name: string, ms: number): Promise<void> {
  console.log(name, "start");
  await sleep(ms);
  console.log(name, "done");
}
worker("a", 30);
worker("b", 10);
worker("c", 20);
```

```checks
steps : 52
count event=Async : 24
max-depth : 4
outcome : Normal
```

### TC-Y24 · A rejection travels up through several awaits

```case
id: TC-Y24
level: TS4
kind: run
differential: yes
stdout: "RangeError deep\nafter\n"
```

```ts
async function f(): Promise<number> { throw new RangeError("deep"); }
async function g(): Promise<number> { return (await f()) + 1; }
async function h(): Promise<void> {
  try {
    await g();
  } catch (e: any) {
    console.log(e.name, e.message);
  }
  console.log("after");
}
h();
```

```checks
steps : 24
count event=Async : 11
max-depth : 4
outcome : Normal
```

### TC-Y25 · return inside try runs finally first

```case
id: TC-Y25
level: TS4
kind: run
differential: yes
stdout: "finally runs\n1\n"
```

```ts
function f(): number {
  try {
    return 1;
  } finally {
    console.log("finally runs");
  }
}
console.log(f());
```

```checks
steps : 7
count event=Async : 0
max-depth : 2
outcome : Normal
```
