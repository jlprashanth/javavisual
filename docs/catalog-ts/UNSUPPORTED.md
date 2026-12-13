# TypeScript test catalog: features not supported yet

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-U01 · Function declarations

```case
id: TC-U01
level: ALL
kind: unsupported
```

```ts
function add(a: number, b: number): number {
  return a + b;
}
console.log(add(1, 2));
```

```checks
diag : UNSUPPORTED "functions"
```

### TC-U02 · Arrow functions

```case
id: TC-U02
level: ALL
kind: unsupported
```

```ts
const double = (n: number) => n * 2;
console.log(double(2));
```

```checks
diag : UNSUPPORTED "arrow functions"
```

### TC-U03 · Arrays

```case
id: TC-U03
level: ALL
kind: unsupported
```

```ts
const a: number[] = [1, 2, 3];
console.log(a);
```

```checks
diag : UNSUPPORTED "arrays"
```

### TC-U04 · Objects

```case
id: TC-U04
level: ALL
kind: unsupported
```

```ts
const o = { x: 1 };
console.log(o.x);
```

```checks
diag : UNSUPPORTED "objects"
```

### TC-U05 · Classes

```case
id: TC-U05
level: ALL
kind: unsupported
```

```ts
class A {
  x: number = 1;
}
console.log(new A().x);
```

```checks
diag : UNSUPPORTED "classes"
```

### TC-U06 · Interfaces

```case
id: TC-U06
level: ALL
kind: unsupported
```

```ts
interface P {
  x: number;
}
let p: P = { x: 1 };
```

```checks
diag : UNSUPPORTED "interfaces"
```

### TC-U07 · Type aliases

```case
id: TC-U07
level: ALL
kind: unsupported
```

```ts
type N = number;
let n: N = 1;
```

```checks
diag : UNSUPPORTED "type aliases"
```

### TC-U08 · try and catch

```case
id: TC-U08
level: ALL
kind: unsupported
```

```ts
try {
  console.log(1);
} catch (e) {
  console.log(2);
}
```

```checks
diag : UNSUPPORTED "try, catch and finally"
```

### TC-U09 · async and await

```case
id: TC-U09
level: ALL
kind: unsupported
```

```ts
async function f() {
  await 1;
}
```

```checks
diag : UNSUPPORTED "async and await"
```

### TC-U10 · Promises

```case
id: TC-U10
level: ALL
kind: unsupported
```

```ts
const p = new Promise((resolve) => resolve(1));
```

```checks
diag : UNSUPPORTED "Promises"
```

### TC-U11 · Generics

```case
id: TC-U11
level: ALL
kind: unsupported
```

```ts
let a: number = identity<number>(1);
```

```checks
diag : UNSUPPORTED "generics"
```

### TC-U12 · Enums

```case
id: TC-U12
level: ALL
kind: unsupported
```

```ts
enum Color { Red, Green }
console.log(Color.Red);
```

```checks
diag : UNSUPPORTED "enums"
```

### TC-U13 · Optional chaining

```case
id: TC-U13
level: ALL
kind: unsupported
```

```ts
let s: any = null;
console.log(s?.length);
```

```checks
diag : UNSUPPORTED "optional chaining (?.)"
```

### TC-U14 · Destructuring

```case
id: TC-U14
level: ALL
kind: unsupported
```

```ts
const [a, b] = [1, 2];
```

```checks
diag : UNSUPPORTED "destructuring"
```

### TC-U15 · Spread

```case
id: TC-U15
level: ALL
kind: unsupported
```

```ts
console.log(...[1, 2]);
```

```checks
diag : UNSUPPORTED "spread and rest"
```

### TC-U16 · for...in

```case
id: TC-U16
level: ALL
kind: unsupported
```

```ts
let o: any = "ab";
for (const k in o) {
  console.log(k);
}
```

```checks
diag : UNSUPPORTED "for...in"
```

### TC-U17 · import

```case
id: TC-U17
level: ALL
kind: unsupported
```

```ts
import { x } from "./y";
```

```checks
diag : UNSUPPORTED "import and export"
```

### TC-U18 · setTimeout

```case
id: TC-U18
level: ALL
kind: unsupported
```

```ts
setTimeout(1, 10);
```

```checks
diag : UNSUPPORTED "timers (setTimeout)"
```

### TC-U19 · BigInt

```case
id: TC-U19
level: ALL
kind: unsupported
```

```ts
let b: bigint = 10n;
```

```checks
diag : UNSUPPORTED "bigint"
```

### TC-U20 · Regular expressions

```case
id: TC-U20
level: ALL
kind: unsupported
```

```ts
let r = /ab+c/;
```

```checks
diag : UNSUPPORTED "regular expressions"
```

### TC-U21 · console.error

```case
id: TC-U21
level: ALL
kind: unsupported
```

```ts
console.error("x");
```

```checks
diag : UNSUPPORTED "console.error and console.warn (they write to the error stream)"
```

### TC-U22 · Math.random

```case
id: TC-U22
level: ALL
kind: unsupported
```

```ts
console.log(Math.random());
```

```checks
diag : UNSUPPORTED "Math.random (it gives a different number each time)"
```

### TC-U23 · JSON

```case
id: TC-U23
level: ALL
kind: unsupported
```

```ts
console.log(JSON.stringify(1));
```

```checks
diag : UNSUPPORTED "JSON"
```

### TC-U24 · Date

```case
id: TC-U24
level: ALL
kind: unsupported
```

```ts
console.log(new Date());
```

```checks
diag : UNSUPPORTED "Date"
```

### TC-U25 · String.split

```case
id: TC-U25
level: ALL
kind: unsupported
```

```ts
let p = "a,b".split(",");
```

```checks
diag : UNSUPPORTED "String.split"
```
