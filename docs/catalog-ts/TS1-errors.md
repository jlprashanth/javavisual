# TypeScript test catalog: TS1 compile errors

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-E01 · Assigning a string to a number variable (TS2322)

```case
id: TC-E01
level: TS1
kind: compile-error
```

```ts
let age: number = "ten";
console.log(age);
```

```checks
diag : COMPILE TS2322 line=1
```

### TC-E02 · Assigning a number to a string variable later (TS2322)

```case
id: TC-E02
level: TS1
kind: compile-error
```

```ts
let word: string = "a";
word = 5;
console.log(word);
```

```checks
diag : COMPILE TS2322 line=2
```

### TC-E03 · Name that does not exist (TS2304)

```case
id: TC-E03
level: TS1
kind: compile-error
```

```ts
let total: number = 1;
console.log(totl);
```

```checks
diag : COMPILE TS2552 line=2
```

### TC-E04 · Name with nothing like it (TS2304)

```case
id: TC-E04
level: TS1
kind: compile-error
```

```ts
let total: number = 1;
console.log(banana);
```

```checks
diag : COMPILE TS2304 line=2
```

### TC-E05 · Use before declaration (TS2448)

```case
id: TC-E05
level: TS1
kind: compile-error
```

```ts
console.log(later);
let later: number = 2;
```

```checks
diag : COMPILE TS2448 line=1
```

### TC-E06 · Assignment to const (TS2588)

```case
id: TC-E06
level: TS1
kind: compile-error
```

```ts
const limit: number = 3;
limit = 4;
console.log(limit);
```

```checks
diag : COMPILE TS2588 line=2
```

### TC-E07 · Used before assigned (TS2454)

```case
id: TC-E07
level: TS1
kind: compile-error
```

```ts
let n: number;
console.log(n);
```

```checks
diag : COMPILE TS2454 line=2
```

### TC-E08 · const without a value (TS1155)

```case
id: TC-E08
level: TS1
kind: compile-error
```

```ts
const c: number;
console.log(c);
```

```checks
diag : COMPILE TS1155 line=1
```

### TC-E09 · Comparing a number with a string (TS2367)

```case
id: TC-E09
level: TS1
kind: compile-error
```

```ts
let n: number = 1;
if (n === "1") {
  console.log("same");
}
```

```checks
diag : COMPILE TS2367 line=2
```

### TC-E10 · Loose equality of different types is also an error (TS2367)

```case
id: TC-E10
level: TS1
kind: compile-error
```

```ts
console.log(1 == "1");
```

```checks
diag : COMPILE TS2367 line=1
```

### TC-E11 · Duplicate let (TS2451)

```case
id: TC-E11
level: TS1
kind: compile-error
```

```ts
let a: number = 1;
let a: number = 2;
console.log(a);
```

```checks
diag : COMPILE TS2451 line=2
```

### TC-E12 · Unknown string method (TS2339)

```case
id: TC-E12
level: TS1
kind: compile-error
```

```ts
let s: string = "abc";
console.log(s.size());
```

```checks
diag : COMPILE TS2339 line=2
```

### TC-E13 · Wrong argument type (TS2345)

```case
id: TC-E13
level: TS1
kind: compile-error
```

```ts
let s: string = "abc";
console.log(s.repeat("2"));
```

```checks
diag : COMPILE TS2345 line=2
```

### TC-E14 · Missing semicolon-free line is fine, but missing brace is a syntax error

```case
id: TC-E14
level: TS1
kind: compile-error
```

```ts
let x: number = 5;
if (x > 3) {
  console.log(x);
```

```checks
diag : SYNTAX TS1005
```

### TC-E15 · Case that can never match (TS2678)

```case
id: TC-E15
level: TS1
kind: compile-error
```

```ts
const day = 3;
switch (day) {
  case 5:
    console.log("five");
    break;
}
```

```checks
diag : COMPILE TS2678 line=3
```

### TC-E16 · Arithmetic on a string (TS2362)

```case
id: TC-E16
level: TS1
kind: compile-error
```

```ts
let s: string = "a";
console.log(s * 2);
```

```checks
diag : COMPILE TS2362 line=2
```

### TC-E17 · break outside a loop (TS1105)

```case
id: TC-E17
level: TS1
kind: compile-error
```

```ts
let a: number = 1;
break;
```

```checks
diag : COMPILE TS1105 line=2
```

### TC-E18 · Wrong number of arguments (TS2554)

```case
id: TC-E18
level: TS1
kind: compile-error
```

```ts
console.log("abc".charAt(1, 2));
```

```checks
diag : COMPILE TS2554 line=1
```

### TC-E19 · Using a possibly undefined value (TS18048)

```case
id: TC-E19
level: TS1
kind: compile-error
```

```ts
const u = undefined;
console.log(u.length);
```

```checks
diag : COMPILE TS18048 line=2
```

### TC-E20 · Boolean variable given a number (TS2322)

```case
id: TC-E20
level: TS1
kind: compile-error
```

```ts
let on: boolean = 1;
console.log(on);
```

```checks
diag : COMPILE TS2322 line=1
```
