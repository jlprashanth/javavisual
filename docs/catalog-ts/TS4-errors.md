# TypeScript test catalog: TS4 compile errors

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-E64 · Top-level await (TS1378)

```case
id: TC-E64
level: TS4
kind: compile-error
```

```ts
async function f(): Promise<number> {
  return 1;
}
const x = await f();
console.log(x);
```

```checks
diag : COMPILE TS1378 line=4
```

### TC-E65 · await in a function that is not async (TS1308)

```case
id: TC-E65
level: TS4
kind: compile-error
```

```ts
function f(): void {
  const x = await Promise.resolve(1);
  console.log(x);
}
f();
```

```checks
diag : COMPILE TS1308 line=2
```

### TC-E66 · An async function must return a Promise (TS1064)

```case
id: TC-E66
level: TS4
kind: compile-error
```

```ts
async function f(): number {
  return 1;
}
f();
```

```checks
diag : COMPILE TS1064 line=1
```

### TC-E67 · A Promise used as a condition (TS2801)

```case
id: TC-E67
level: TS4
kind: compile-error
```

```ts
async function ready(): Promise<boolean> {
  return true;
}
if (ready()) {
  console.log("ready");
}
```

```checks
diag : COMPILE TS2801 line=4
```

### TC-E68 · A Promise where a number is needed (TS2322)

```case
id: TC-E68
level: TS4
kind: compile-error
```

```ts
async function get(): Promise<number> {
  return 1;
}
const n: number = get();
console.log(n);
```

```checks
diag : COMPILE TS2322 line=4
```

### TC-E69 · A property of a Promise (TS2339)

```case
id: TC-E69
level: TS4
kind: compile-error
```

```ts
async function get(): Promise<string> {
  return "x";
}
console.log(get().length);
```

```checks
diag : COMPILE TS2339 line=4
```

### TC-E70 · The wrong type given to resolve (TS2345)

```case
id: TC-E70
level: TS4
kind: compile-error
```

```ts
const p = new Promise<number>(resolve => resolve("a"));
console.log(p);
```

```checks
diag : COMPILE TS2345 line=1
```

### TC-E71 · The error of a catch is unknown (TS18046)

```case
id: TC-E71
level: TS4
kind: compile-error
```

```ts
try {
  console.log(1);
} catch (e) {
  console.log(e.message);
}
```

```checks
diag : COMPILE TS18046 line=4
```

### TC-E72 · setTimeout needs a function first (TS2769)

```case
id: TC-E72
level: TS4
kind: compile-error
```

```ts
setTimeout(5, 100);
```

```checks
diag : COMPILE TS2769 line=1
```

### TC-E73 · An async function that forgets to return (TS2355)

```case
id: TC-E73
level: TS4
kind: compile-error
```

```ts
async function get(): Promise<number> {
  console.log("hi");
}
get();
```

```checks
diag : COMPILE TS2355 line=1
```

### TC-E74 · A try with no catch or finally (TS1472)

```case
id: TC-E74
level: TS4
kind: compile-error
```

```ts
try {
  console.log(1);
}
```

```checks
diag : SYNTAX TS1472 line=4
```

### TC-E75 · Returning a value from a Promise<void> function (TS2322)

```case
id: TC-E75
level: TS4
kind: compile-error
```

```ts
async function f(): Promise<void> {
  return 5;
}
f();
```

```checks
diag : COMPILE TS2322 line=2
```
