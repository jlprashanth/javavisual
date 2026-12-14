# TypeScript test catalog: features not supported yet

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-U01 · Getters and setters

```case
id: TC-U01
level: ALL
kind: unsupported
```

```ts
class Box {
  private _v: number = 1;
  get value(): number {
    return this._v;
  }
}
console.log(new Box().value);
```

```checks
diag : UNSUPPORTED "getters and setters"
```

### TC-U02 · Class expressions

```case
id: TC-U02
level: ALL
kind: unsupported
```

```ts
const Box = class {
  x: number = 1;
};
console.log(new Box().x);
```

```checks
diag : UNSUPPORTED "class expressions"
```

### TC-U03 · Array iterators

```case
id: TC-U03
level: ALL
kind: unsupported
```

```ts
const it = [1, 2].keys();
console.log(it);
```

```checks
diag : UNSUPPORTED "array iterators (keys, values, entries)"
```

### TC-U04 · Object.freeze

```case
id: TC-U04
level: ALL
kind: unsupported
```

```ts
const o = Object.freeze({ a: 1 });
console.log(o.a);
```

```checks
diag : UNSUPPORTED "Object.freeze"
```

### TC-U05 · Abstract classes

```case
id: TC-U05
level: ALL
kind: unsupported
```

```ts
abstract class Shape {
  abstract area(): number;
}
```

```checks
diag : UNSUPPORTED "abstract classes"
```

### TC-U06 · Utility types

```case
id: TC-U06
level: ALL
kind: unsupported
```

```ts
let p: Partial<{ a: number }> = {};
console.log(p);
```

```checks
diag : UNSUPPORTED "utility types such as Partial and Pick"
```

### TC-U07 · as const

```case
id: TC-U07
level: ALL
kind: unsupported
```

```ts
let pair = [1, 2] as const;
console.log(pair);
```

```checks
diag : UNSUPPORTED "as const"
```

### TC-U08 · setInterval

```case
id: TC-U08
level: ALL
kind: unsupported
```

```ts
let n = 0;
const id = setInterval(() => {
  n++;
}, 100);
```

```checks
diag : UNSUPPORTED "timers other than setTimeout and clearTimeout (setInterval, setImmediate)"
```

### TC-U09 · Printing an Error

```case
id: TC-U09
level: ALL
kind: unsupported
```

```ts
const err = new Error("boom");
console.log(err);
```

```checks
diag : UNSUPPORTED "printing an Error object (Node shows its stack trace)"
```

### TC-U10 · Promise.any

```case
id: TC-U10
level: ALL
kind: unsupported
```

```ts
Promise.any([Promise.resolve(1)]).then(v => console.log(v));
```

```checks
diag : UNSUPPORTED "Promise.any"
```

### TC-U11 · Generic arrow functions

```case
id: TC-U11
level: ALL
kind: unsupported
```

```ts
const id = <T,>(x: T): T => x;
console.log(id(1));
```

```checks
diag : UNSUPPORTED "generic arrow functions and type assertions with <>"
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

### TC-U13 · this outside a class

```case
id: TC-U13
level: ALL
kind: unsupported
```

```ts
function show() {
  console.log(this);
}
show();
```

```checks
diag : UNSUPPORTED "this outside a class"
```

### TC-U14 · call, apply and bind

```case
id: TC-U14
level: ALL
kind: unsupported
```

```ts
function hi(): void {
  console.log("hi");
}
hi.call(null);
```

```checks
diag : UNSUPPORTED "call, apply and bind"
```

### TC-U15 · new Array(n)

```case
id: TC-U15
level: ALL
kind: unsupported
```

```ts
const a = new Array(3);
console.log(a.length);
```

```checks
diag : UNSUPPORTED "new Array(n) (an array with empty slots)"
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

### TC-U18 · Generators

```case
id: TC-U18
level: ALL
kind: unsupported
```

```ts
function* count() {
  yield 1;
}
```

```checks
diag : UNSUPPORTED "generators"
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

### TC-U23 · Object functions that are not modelled

```case
id: TC-U23
level: ALL
kind: unsupported
```

```ts
console.log(Object.getOwnPropertyNames({ a: 1 }));
```

```checks
diag : UNSUPPORTED "Object.getOwnPropertyNames"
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

### TC-U25 · String.localeCompare

```case
id: TC-U25
level: ALL
kind: unsupported
```

```ts
console.log("a".localeCompare("b"));
```

```checks
diag : UNSUPPORTED "String.localeCompare"
```
