# TypeScript test catalog: TS2 compile errors

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-E21 · Wrong argument type (TS2345)

```case
id: TC-E21
level: TS2
kind: compile-error
```

```ts
function area(w: number, h: number): number {
  return w * h;
}
console.log(area(3, "4"));
```

```checks
diag : COMPILE TS2345 line=4
```

### TC-E22 · Too few arguments (TS2554)

```case
id: TC-E22
level: TS2
kind: compile-error
```

```ts
function add(a: number, b: number): number {
  return a + b;
}
console.log(add(1));
```

```checks
diag : COMPILE TS2554 line=4
```

### TC-E23 · Too many arguments (TS2554)

```case
id: TC-E23
level: TS2
kind: compile-error
```

```ts
function add(a: number, b: number): number {
  return a + b;
}
console.log(add(1, 2, 3));
```

```checks
diag : COMPILE TS2554 line=4
```

### TC-E24 · Return type does not match (TS2322)

```case
id: TC-E24
level: TS2
kind: compile-error
```

```ts
function name(): string {
  return 42;
}
console.log(name());
```

```checks
diag : COMPILE TS2322 line=2
```

### TC-E25 · A missing return on some path (TS2366)

```case
id: TC-E25
level: TS2
kind: compile-error
```

```ts
function sign(n: number): number {
  if (n > 0) {
    return 1;
  } else if (n < 0) {
    return -1;
  }
}
console.log(sign(2));
```

```checks
diag : COMPILE TS2366 line=1
```

### TC-E26 · A parameter with no type (TS7006)

```case
id: TC-E26
level: TS2
kind: compile-error
```

```ts
function twice(x) {
  return x * 2;
}
console.log(twice(2));
```

```checks
diag : COMPILE TS7006 line=1
```

### TC-E27 · Property that does not exist on an object (TS2339)

```case
id: TC-E27
level: TS2
kind: compile-error
```

```ts
const point = { x: 1, y: 2 };
console.log(point.z);
```

```checks
diag : COMPILE TS2339 line=2
```

### TC-E28 · Misspelled property gets a suggestion (TS2339)

```case
id: TC-E28
level: TS2
kind: compile-error
```

```ts
const user = { name: "Ann", age: 30 };
console.log(user.nmae);
```

```checks
diag : COMPILE TS2339 line=2
```

### TC-E29 · Missing property in an object literal (TS2741)

```case
id: TC-E29
level: TS2
kind: compile-error
```

```ts
interface Point { x: number; y: number }
const p: Point = { x: 1 };
console.log(p);
```

```checks
diag : COMPILE TS2741 line=2
```

### TC-E30 · Extra property in an object literal (TS2353)

```case
id: TC-E30
level: TS2
kind: compile-error
```

```ts
interface Point { x: number; y: number }
const p: Point = { x: 1, y: 2, z: 3 };
console.log(p);
```

```checks
diag : COMPILE TS2353 line=2
```

### TC-E31 · Wrong type for a property (TS2322)

```case
id: TC-E31
level: TS2
kind: compile-error
```

```ts
const person: { name: string; age: number } = { name: "Ann", age: "thirty" };
console.log(person);
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E32 · Calling something that is not a function (TS2349)

```case
id: TC-E32
level: TS2
kind: compile-error
```

```ts
const n: number = 5;
console.log(n());
```

```checks
diag : COMPILE TS2349 line=2
```

### TC-E33 · Array of numbers gets a string (TS2345)

```case
id: TC-E33
level: TS2
kind: compile-error
```

```ts
const xs: number[] = [1, 2];
xs.push("three");
console.log(xs);
```

```checks
diag : COMPILE TS2345 line=2
```

### TC-E34 · Array method that does not exist (TS2339)

```case
id: TC-E34
level: TS2
kind: compile-error
```

```ts
const xs: number[] = [1, 2];
xs.add(3);
console.log(xs);
```

```checks
diag : COMPILE TS2339 line=2
```

### TC-E35 · Assigning to a const (TS2588)

```case
id: TC-E35
level: TS2
kind: compile-error
```

```ts
const limit: number = 10;
limit = 20;
console.log(limit);
```

```checks
diag : COMPILE TS2588 line=2
```

### TC-E36 · Assigning to a readonly property (TS2540)

```case
id: TC-E36
level: TS2
kind: compile-error
```

```ts
class Box {
  readonly size: number = 1;
}
const b = new Box();
b.size = 2;
console.log(b);
```

```checks
diag : COMPILE TS2540 line=5
```

### TC-E37 · Private member used outside its class (TS2341)

```case
id: TC-E37
level: TS2
kind: compile-error
```

```ts
class Account {
  private balance: number = 0;
}
const a = new Account();
console.log(a.balance);
```

```checks
diag : COMPILE TS2341 line=5
```

### TC-E38 · Class field never set (TS2564)

```case
id: TC-E38
level: TS2
kind: compile-error
```

```ts
class Tag {
  label: string;
}
console.log(new Tag());
```

```checks
diag : COMPILE TS2564 line=2
```

### TC-E39 · Constructor called with the wrong arguments (TS2554)

```case
id: TC-E39
level: TS2
kind: compile-error
```

```ts
class Pt {
  constructor(public x: number, public y: number) {}
}
console.log(new Pt(1));
```

```checks
diag : COMPILE TS2554 line=4
```

### TC-E40 · A class used as a function without new (TS2348)

```case
id: TC-E40
level: TS2
kind: compile-error
```

```ts
class Pt {
  x: number = 0;
}
console.log(Pt());
```

```checks
diag : COMPILE TS2348 line=4
```

### TC-E41 · super missing in a derived constructor (TS2377)

```case
id: TC-E41
level: TS2
kind: compile-error
```

```ts
class A {
  constructor(public n: number) {}
}
class B extends A {
  constructor() {
    console.log("b");
  }
}
console.log(new B());
```

```checks
diag : COMPILE TS2377 line=5
```

### TC-E42 · Using a class before it is declared (TS2449)

```case
id: TC-E42
level: TS2
kind: compile-error
```

```ts
const a = new Late();
class Late {
  v: number = 1;
}
console.log(a);
```

```checks
diag : COMPILE TS2449 line=1
```

### TC-E43 · A function result stored with the wrong type (TS2322)

```case
id: TC-E43
level: TS2
kind: compile-error
```

```ts
function len(s: string): number {
  return s.length;
}
const label: string = len("abc");
console.log(label);
```

```checks
diag : COMPILE TS2322 line=4
```

### TC-E44 · null used where a number is needed (TS2322)

```case
id: TC-E44
level: TS2
kind: compile-error
```

```ts
let n: number = null;
console.log(n);
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E45 · Arrow function returns the wrong type (TS2322)

```case
id: TC-E45
level: TS2
kind: compile-error
```

```ts
const f: (x: number) => string = (x) => x * 2;
console.log(f(2));
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E46 · Callback with the wrong parameter type (TS2345)

```case
id: TC-E46
level: TS2
kind: compile-error
```

```ts
const xs: number[] = [1, 2, 3];
const out = xs.map((s: string) => s.length);
console.log(out);
```

```checks
diag : COMPILE TS2345 line=2
```

### TC-E47 · Destructuring a property that is not there (TS2339)

```case
id: TC-E47
level: TS2
kind: compile-error
```

```ts
const o = { a: 1 };
const { b } = o;
console.log(b);
```

```checks
diag : COMPILE TS2339 line=2
```

### TC-E48 · Destructuring a number as an array (TS2488)

```case
id: TC-E48
level: TS2
kind: compile-error
```

```ts
const n: number = 5;
const [a] = n;
console.log(a);
```

```checks
diag : COMPILE TS2488 line=2
```

### TC-E49 · Wrong type in a function argument that is an object (TS2322)

```case
id: TC-E49
level: TS2
kind: compile-error
```

```ts
function show(p: { x: number }): void {
  console.log(p.x);
}
show({ x: "1" });
```

```checks
diag : COMPILE TS2322 line=4
```

### TC-E50 · Index with a string on an array (TS7015)

```case
id: TC-E50
level: TS2
kind: compile-error
```

```ts
const xs = [1, 2, 3];
console.log(xs["a"]);
```

```checks
diag : COMPILE TS7015 line=2
```

### TC-E51 · Comparing a number with a string (TS2367)

```case
id: TC-E51
level: TS2
kind: compile-error
```

```ts
function f(n: number): boolean {
  return n === "1";
}
console.log(f(1));
```

```checks
diag : COMPILE TS2367 line=2
```

### TC-E52 · Using a variable of a function's inner scope outside (TS2304)

```case
id: TC-E52
level: TS2
kind: compile-error
```

```ts
function f(): number {
  const inner: number = 1;
  return inner;
}
console.log(inner);
```

```checks
diag : COMPILE TS2304 line=5
```

### TC-E53 · A method that does not exist on a class (TS2339)

```case
id: TC-E53
level: TS2
kind: compile-error
```

```ts
class Dog {
  bark(): string { return "woof"; }
}
const d = new Dog();
console.log(d.meow());
```

```checks
diag : COMPILE TS2339 line=5
```

### TC-E54 · Implementing an interface without a member (TS2420)

```case
id: TC-E54
level: TS2
kind: compile-error
```

```ts
interface Shape { area(): number }
class Sq implements Shape {
  side: number = 1;
}
console.log(new Sq());
```

```checks
diag : COMPILE TS2420 line=2
```

### TC-E55 · A spread that is not an array (TS2488)

```case
id: TC-E55
level: TS2
kind: compile-error
```

```ts
const n: number = 5;
const xs = [...n];
console.log(xs);
```

```checks
diag : COMPILE TS2488 line=2
```

### TC-E56 · for...of over a number (TS2488)

```case
id: TC-E56
level: TS2
kind: compile-error
```

```ts
const n: number = 5;
for (const d of n) {
  console.log(d);
}
```

```checks
diag : COMPILE TS2488 line=2
```

### TC-E57 · Assigning a function with the wrong shape (TS2322)

```case
id: TC-E57
level: TS2
kind: compile-error
```

```ts
let f: (a: number) => number = (a: number, b: number) => a + b;
console.log(f(1));
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E58 · map result stored with the wrong type (TS2322)

```case
id: TC-E58
level: TS2
kind: compile-error
```

```ts
const lens: number[] = ["a", "bb"].map((s) => s.toUpperCase());
console.log(lens);
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E59 · Missing comma between object properties is a syntax error (TS1005)

```case
id: TC-E59
level: TS2
kind: compile-error
```

```ts
const o = { a: 1 b: 2 };
console.log(o);
```

```checks
diag : SYNTAX TS1005
```

### TC-E60 · Unclosed function body is a syntax error (TS1005)

```case
id: TC-E60
level: TS2
kind: compile-error
```

```ts
function f(): number {
  return 1;
console.log(f());
```

```checks
diag : SYNTAX TS1005
```

### TC-E61 · this used as a number in a static method (TS2322)

```case
id: TC-E61
level: TS2
kind: compile-error
```

```ts
class C {
  static count: number = 0;
  static bump(): void {
    C.count = "x";
  }
}
C.bump();
```

```checks
diag : COMPILE TS2322 line=4
```

### TC-E62 · Interface method called with wrong argument (TS2345)

```case
id: TC-E62
level: TS2
kind: compile-error
```

```ts
interface Greeter { greet(name: string): string }
const g: Greeter = { greet: (n: string) => "hi " + n };
console.log(g.greet(5));
```

```checks
diag : COMPILE TS2345 line=3
```

### TC-E63 · Unknown name used in a closure (TS2304)

```case
id: TC-E63
level: TS2
kind: compile-error
```

```ts
function make() {
  return () => counter + 1;
}
console.log(make()());
```

```checks
diag : COMPILE TS2304 line=2
```
