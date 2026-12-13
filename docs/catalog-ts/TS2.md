# TypeScript test catalog: TS2: functions, closures, objects, arrays, classes

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-F01 · A function call: Call step, parameters, Return step and its value

```case
id: TC-F01
level: TS2
kind: run
differential: yes
stdout: "5\n"
```

```ts
function add(a: number, b: number): number {
  return a + b;
}
const total: number = add(2, 3);
console.log(total);
```

```checks
steps : 6
count event=Call : 1
count event=Return : 1
var line=2 event=Return : a=2; b=3
var line=4 event=Declare : total=5
max-depth : 2
outcome : Normal
```

### TC-F02 · A call used only as a statement makes no step of its own

```case
id: TC-F02
level: TS2
kind: run
differential: yes
stdout: "hello Ann\nhello Bob\n"
```

```ts
function greet(name: string): void {
  console.log("hello " + name);
}
greet("Ann");
greet("Bob");
```

```checks
steps : 8
count event=Call : 2
count event=Return : 2
out line=2 event=Print hit=1 : "hello Ann\n"
max-depth : 2
outcome : Normal
```

### TC-F03 · Arguments are evaluated left to right, then the Call step

```case
id: TC-F03
level: TS2
kind: run
differential: yes
stdout: "1 2 3\n"
```

```ts
function show(a: number, b: number, c: number): void {
  console.log(a, b, c);
}
let n: number = 1;
show(n++, n++, n++);
```

```checks
steps : 9
count event=Assign : 3
var line=1 event=Call : a=1; b=2; c=3
var line=5 event=Assign hit=3 : n=4
outcome : Normal
```

### TC-F04 · Recursion: one frame per call, depth shown

```case
id: TC-F04
level: TS2
kind: run
differential: yes
stdout: "24\n"
```

```ts
function fact(n: number): number {
  if (n <= 1) {
    return 1;
  }
  return n * fact(n - 1);
}
console.log(fact(4));
```

```checks
steps : 15
count event=Call : 4
max-depth : 5
var line=3 event=Return : n=1
outcome : Normal
```

### TC-F05 · Default values, optional parameters and rest

```case
id: TC-F05
level: TS2
kind: run
differential: yes
stdout: "11 3 6 8\n"
```

```ts
function f(a: number, b: number = 10, c?: number, ...more: number[]): number {
  return a + b + (c ?? 0) + more.length;
}
console.log(f(1), f(1, 2), f(1, 2, 3), f(1, 2, 3, 4, 5));
```

```checks
steps : 11
count event=Call : 4
var line=1 event=Call hit=1 : a=1; b=10; c=undefined
var line=1 event=Call hit=4 : a=1; b=2; c=3; more=[4, 5]
outcome : Normal
```

### TC-F06 · Falling off the end returns undefined; return; does too

```case
id: TC-F06
level: TS2
kind: run
differential: yes
stdout: "undefined\nnegative\n"
```

```ts
function nothing(): void {}
function early(x: number): void {
  if (x > 0) {
    return;
  }
  console.log("negative");
}
console.log(nothing());
early(1);
early(-1);
```

```checks
steps : 12
count event=Return : 3
out line=8 event=Print : "undefined\n"
outcome : Normal
```

### TC-F07 · Function declarations are hoisted; calling one before its line works

```case
id: TC-F07
level: TS2
kind: run
differential: yes
stdout: "8\n"
```

```ts
console.log(double(4));
function double(x: number): number {
  return x * 2;
}
```

```checks
steps : 5
count event=Call : 1
var line=2 event=Call : x=4
outcome : Normal
```

### TC-F08 · Function expression and arrow function in a const

```case
id: TC-F08
level: TS2
kind: run
differential: yes
stdout: "9 27\n"
```

```ts
const square = function (x: number): number {
  return x * x;
};
const cube = (x: number): number => x * x * x;
console.log(square(3), cube(3));
```

```checks
steps : 9
count event=Call : 2
var line=1 event=Call : x=3
var line=4 event=Call : x=3
outcome : Normal
```

### TC-C01 · A closure keeps a variable alive: a counter

```case
id: TC-C01
level: TS2
kind: run
differential: yes
stdout: "1\n2\n"
```

```ts
function makeCounter() {
  let count: number = 0;
  return function (): number {
    count = count + 1;
    return count;
  };
}
const next = makeCounter();
console.log(next());
console.log(next());
```

```checks
steps : 14
count event=Call : 3
var line=3 event=Return : count=0
var line=5 event=Return hit=2 : count=2
out line=10 event=Print : "1\n2\n"
outcome : Normal
```

### TC-C02 · Two closures from one call share the variable

```case
id: TC-C02
level: TS2
kind: run
differential: yes
stdout: "2\n"
```

```ts
function pair() {
  let n: number = 0;
  const up = () => { n++; return n; };
  const peek = () => n;
  return { up, peek };
}
const p = pair();
p.up();
p.up();
console.log(p.peek());
```

```checks
steps : 17
count event=Call : 4
var line=4 event=Return : n=2
outcome : Normal
```

### TC-C03 · let in a for loop gives each round its own variable; var shares one

```case
id: TC-C03
level: TS2
kind: run
differential: yes
stdout: "[ 0, 1, 2 ] [ 3, 3, 3 ]\n"
```

```ts
const withLet: (() => number)[] = [];
for (let i = 0; i < 3; i++) {
  withLet.push(() => i);
}
var withVar: (() => number)[] = [];
for (var j = 0; j < 3; j++) {
  withVar.push(() => j);
}
console.log(withLet.map((f) => f()), withVar.map((f) => f()));
```

```checks
steps : 51
count event=Call : 12
var line=3 event=Return hit=1 : i=0
var line=3 event=Return hit=2 : i=1
var line=3 event=Return hit=3 : i=2
out line=9 event=Print : "[ 0, 1, 2 ] [ 3, 3, 3 ]\n"
outcome : Normal
```

### TC-C04 · A function that returns a function: the inner one remembers its parameter

```case
id: TC-C04
level: TS2
kind: run
differential: yes
stdout: "6 11\n"
```

```ts
const adder = (n: number) => (x: number) => x + n;
const add5 = adder(5);
const add10 = adder(10);
console.log(add5(1), add10(1));
```

```checks
steps : 14
count event=Call : 4
var line=1 event=Call hit=3 : x=1; n=5
var line=1 event=Call hit=4 : x=1; n=10
outcome : Normal
```

### TC-O01 · An object literal: its fields, then a read and a write

```case
id: TC-O01
level: TS2
kind: run
differential: yes
stdout: "12 { x: 10, y: 2 }\n"
```

```ts
const point = { x: 1, y: 2 };
point.x = 10;
console.log(point.x + point.y, point);
```

```checks
steps : 5
events line=2 event=Assign : Assign(.x 1->10 =)
out line=3 event=Print : "12 { x: 10, y: 2 }\n"
outcome : Normal
```

### TC-O02 · Two names for one object: a change through one is seen through the other

```case
id: TC-O02
level: TS2
kind: run
differential: yes
stdout: "2 true\n"
```

```ts
const a = { n: 1 };
const b = a;
b.n = 2;
console.log(a.n, a === b);
```

```checks
steps : 6
events line=3 event=Assign : Assign(.n 1->2 =)
outcome : Normal
```

### TC-O03 · Nested objects and arrays print like Node

```case
id: TC-O03
level: TS2
kind: run
differential: yes
stdout: "{\n  name: 'x',\n  list: [ 1, 2, { deep: true } ],\n  inner: { a: { b: [Object] } }\n}\n"
```

```ts
const data = { name: "x", list: [1, 2, { deep: true }], inner: { a: { b: { c: 1 } } } };
console.log(data);
```

```checks
steps : 4
outcome : Normal
```

### TC-O04 · Destructuring objects and arrays, with defaults and rest

```case
id: TC-O04
level: TS2
kind: run
differential: yes
stdout: "1 5 { p: 2, q: 3 } 10 9 [ 40, 50 ]\n"
```

```ts
const obj: { x: number; y?: number; p: number; q: number } = { x: 1, p: 2, q: 3 };
const { x, y = 5, ...others } = obj;
const list: (number | undefined)[] = [10, 20, undefined, 40, 50];
const [first, , third = 9, ...tail] = list;
console.log(x, y, others, first, third, tail);
```

```checks
steps : 11
var line=2 event=Declare hit=2 : x=1; y=5
var line=4 event=Declare hit=3 : first=10; third=9; tail=[40, 50]
outcome : Normal
```

### TC-O05 · Spread copies: the copy is a different object

```case
id: TC-O05
level: TS2
kind: run
differential: yes
stdout: "{ a: 1, b: 2 } { a: 1, b: 3, c: 4 } [ 0, 1, 2, 3 ]\n"
```

```ts
const base = { a: 1, b: 2 };
const copy = { ...base, b: 3, c: 4 };
const nums = [1, 2];
const more = [0, ...nums, 3];
console.log(base, copy, more);
```

```checks
steps : 7
outcome : Normal
```

### TC-A01 · push, pop and length: each change is an Op step

```case
id: TC-A01
level: TS2
kind: run
differential: yes
stdout: "[ 1, 2 ] 3 2\n"
```

```ts
const xs: number[] = [];
xs.push(1);
xs.push(2, 3);
const last = xs.pop();
console.log(xs, last, xs.length);
```

```checks
steps : 8
count event=Op : 3
events line=4 event=Op : Op(pop)
var line=5 event=Print : last=3; xs=[1, 2]
outcome : Normal
```

### TC-A02 · map, filter and reduce call the callback once per element

```case
id: TC-A02
level: TS2
kind: run
differential: yes
stdout: "[ 2, 4, 6, 8 ] [ 2, 4 ] 10\n"
```

```ts
const nums = [1, 2, 3, 4];
const doubled = nums.map((n) => n * 2);
const evens = nums.filter((n) => n % 2 === 0);
const sum = nums.reduce((acc, n) => acc + n, 0);
console.log(doubled, evens, sum);
```

```checks
steps : 31
count event=Call : 12
count event=Op : 0
var line=4 event=Call hit=4 : acc=6; n=4
outcome : Normal
```

### TC-A03 · for...of over an array; an element write

```case
id: TC-A03
level: TS2
kind: run
differential: yes
stdout: "6 [ 99, 1, 2 ]\n"
```

```ts
const xs = [3, 1, 2];
let total = 0;
for (const x of xs) {
  total += x;
}
xs[0] = 99;
console.log(total, xs);
```

```checks
steps : 16
count event=Condition : 4
events line=6 event=Assign : Assign([0] 3->99 =)
var line=4 event=Assign hit=3 : total=6
outcome : Normal
```

### TC-A04 · sort with a comparison function, and reverse

```case
id: TC-A04
level: TS2
kind: run
differential: yes
stdout: "[ 1, 9, 10, 100 ]\n[ 100, 10, 9, 1 ]\n"
```

```ts
const xs = [10, 9, 1, 100];
xs.sort((a, b) => a - b);
console.log(xs);
xs.reverse();
console.log(xs);
```

```checks
count event=Op : 2
var line=2 event=Op : xs=[1, 9, 10, 100]
var line=4 event=Op : xs=[100, 10, 9, 1]
outcome : Normal
```

### TC-K01 · A class: New step, constructor frame and a method call

```case
id: TC-K01
level: TS2
kind: run
differential: yes
stdout: "2 Counter { label: 'clicks', count: 2 }\n"
```

```ts
class Counter {
  count: number = 0;
  constructor(public label: string) {}
  inc(): number {
    this.count++;
    return this.count;
  }
}
const c = new Counter("clicks");
c.inc();
console.log(c.inc(), c);
```

```checks
steps : 16
count event=New : 1
count event=Call : 3
max-depth : 2
var line=3 event=Call : label="clicks"
events event=Assign line=2 : Assign(.count undefined->0 =)
outcome : Normal
```

### TC-K02 · Inheritance: super call, an overridden method and super.method()

```case
id: TC-K02
level: TS2
kind: run
differential: yes
stdout: "Rex makes a sound: woof\n"
```

```ts
class Animal {
  constructor(protected name: string) {}
  speak(): string {
    return this.name + " makes a sound";
  }
}
class Dog extends Animal {
  constructor(name: string) {
    super(name);
  }
  speak(): string {
    return super.speak() + ": woof";
  }
}
console.log(new Dog("Rex").speak());
```

```checks
steps : 15
count event=Call : 4
max-depth : 3
events event=Call : Call(new Dog) | Call(new Animal) | Call(Dog.speak) | Call(Animal.speak)
outcome : Normal
```

### TC-K03 · Static fields and methods belong to the class

```case
id: TC-K03
level: TS2
kind: run
differential: yes
stdout: "1 2 3\n1\n"
```

```ts
class Id {
  static next: number = 1;
  readonly id: number;
  constructor() {
    this.id = Id.next++;
  }
  static reset(): void {
    Id.next = 1;
  }
}
const a = new Id();
const b = new Id();
console.log(a.id, b.id, Id.next);
Id.reset();
console.log(Id.next);
```

```checks
steps : 20
events event=Assign : Assign(next 1->2 ++) | Assign(.id undefined->1 =) | Assign(next 2->3 ++) | Assign(.id undefined->2 =) | Assign(next 3->1 =)
outcome : Normal
```

### TC-K04 · A class without a constructor makes no frame; field initialisers run in the creator

```case
id: TC-K04
level: TS2
kind: run
differential: yes
stdout: "Box { items: [], size: 0 }\n"
```

```ts
class Box {
  items: number[] = [];
  size: number = 0;
}
const box = new Box();
console.log(box);
```

```checks
steps : 8
count event=Call : 0
count event=New : 1
events event=Assign : Assign(.items undefined->[] =) | Assign(.size undefined->0 =)
outcome : Normal
```

### TC-N01 · null, undefined, ?. and ??

```case
id: TC-N01
level: TS2
kind: run
differential: yes
stdout: "undefined none 1\n"
```

```ts
function find(xs: string[], k: string): string | undefined {
  return xs.includes(k) ? k : undefined;
}
const r = find(["a"], "b");
console.log(r?.length, r ?? "none", find(["a"], "a")?.length);
```

```checks
steps : 8
count event=Call : 2
outcome : Normal
```

### TC-I01 · Interfaces and type aliases are erased; they only check the code

```case
id: TC-I01
level: TS2
kind: run
differential: yes
stdout: "square 4 7\n"
```

```ts
interface Shape { name: string; area(): number }
type Id = number | string;
const sq: Shape = { name: "square", area: () => 4 };
const id: Id = 7;
console.log(sq.name, sq.area(), id);
```

```checks
steps : 7
outcome : Normal
```

### TC-X01 · An uncaught error in a function: Throw, then one Unwind per frame

```case
id: TC-X01
level: TS2
kind: run
differential: yes
stdout: "start\n"
```

```ts
function inner(n: number): number {
  if (n === 0) {
    throw new Error("bottom");
  }
  return inner(n - 1);
}
function outer(): void {
  inner(2);
}
console.log("start");
outer();
```

```checks
steps : 15
count event=Unwind : 5
count event=Throw : 1
max-depth : 5
outcome : Uncaught Error "bottom"
```

### TC-X02 · Reading a property of undefined is a TypeError

```case
id: TC-X02
level: TS2
kind: run
differential: yes
stdout: "before\n"
```

```ts
const config: { port?: { n: number } } = {};
console.log("before");
console.log(config.port!.n);
```

```checks
steps : 5
count event=Throw : 1
outcome : Uncaught TypeError "Cannot read properties of undefined (reading 'n')"
```

### TC-X03 · Calling something that is not a function

```case
id: TC-X03
level: TS2
kind: run
differential: yes
stdout: ""
```

```ts
const table: { [k: string]: () => number } = {};
table.go();
```

```checks
steps : 4
outcome : Uncaught TypeError "table.go is not a function"
```

### TC-X04 · Endless recursion stops with a RangeError

```case
id: TC-X04
level: TS2
kind: run
differential: yes
stdout: ""
```

```ts
function loop(n: number): number {
  return loop(n + 1) + 1;
}
loop(0);
```

```checks
outcome : Uncaught RangeError "Maximum call stack size exceeded"
max-depth : 200
```

### TC-X05 · A variable used before its let is a ReferenceError

```case
id: TC-X05
level: TS2
kind: run
differential: yes
stdout: ""
```

```ts
function show(): number {
  return value;
}
console.log(show());
let value: number = 1;
```

```checks
steps : 5
count event=Call : 1
outcome : Uncaught ReferenceError "Cannot access 'value' before initialization"
```
