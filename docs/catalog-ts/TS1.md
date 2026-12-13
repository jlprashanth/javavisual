# TypeScript test catalog: TS1: numbers, strings, booleans, variables, control flow, console.log

Programs are checked with the TypeScript compiler 5.9 (strict) and run with Node.js 22 (`scripts/ts-tools/oracle.mjs`); every `stdout` below was recorded from Node by `scripts/ts-tools/record-catalog.mjs`, never typed by hand. Format: `docs/INTERPRETER_SPEC.md` section 9.1, with a `ts` code block.

### TC-T01 · Baseline step counting: declarations and one print

Start, three Declare steps, one Print, End.

```case
id: TC-T01
level: TS1
kind: run
differential: yes
stdout: "sum 14 20\n"
```

```ts
let a: number = 2 + 3 * 4;
const b: number = (2 + 3) * 4;
let c: string = "sum";
console.log(c, a, b);
```

```checks
steps : 6
var line=3 hit=1 : a=14; b=20
outcome : Normal
```

### TC-T02 · Division is not integer division; remainder takes the sign of the left operand

```case
id: TC-T02
level: TS1
kind: run
differential: yes
stdout: "3.5\n-3.5\n1\n-1\n1\n0.5\n2\n1.5\n"
```

```ts
console.log(7 / 2);
console.log(-7 / 2);
console.log(7 % 3);
console.log(-7 % 3);
console.log(7 % -3);
console.log(1 / 2);
console.log(2 / 3 * 3);
console.log(5.5 % 2);
```

```checks
steps : 10
```

### TC-T03 · Floating point: 0.1 + 0.2 and friends

```case
id: TC-T03
level: TS1
kind: run
differential: yes
stdout: "0.30000000000000004\nfalse\n0.75\n0.3333333333333333\n110.00000000000001\n123456789.12345679\n5e-7 1e+21 1e-7 1.23e-18 9007199254740992 1.1805916207174113e+21\n"
```

```ts
console.log(0.1 + 0.2);
console.log(0.1 + 0.2 === 0.3);
console.log(0.5 + 0.25);
console.log(1 / 3);
console.log(100 * 1.1);
console.log(123456789.123456789);
console.log(5e-7, 1e21, 1e-7, 123e-20, 2 ** 53, 2 ** 70);
```

### TC-T04 · Division by zero, NaN and Infinity do not stop the program

```case
id: TC-T04
level: TS1
kind: run
differential: yes
stdout: "Infinity\n-Infinity\nNaN\nfalse\ntrue\n-0 -0 -Infinity\nNaN NaN\n"
```

```ts
console.log(1 / 0);
console.log(-1 / 0);
console.log(0 / 0);
console.log(0 / 0 === 0 / 0);
console.log(Number.isNaN(0 / 0));
console.log(-0, 0 * -1, 1 / (0 * -1));
console.log(5 % 0, Infinity - Infinity);
```

### TC-T05 · Strings: concatenation, plus with numbers, template literals

```case
id: TC-T05
level: TS1
kind: run
differential: yes
stdout: "n is 3\n33\n123\nHello Ada, 3 + 3 = 6\nanullundefinedtrue\nx11 2x\n"
```

```ts
const name: string = "Ada";
let n: number = 3;
console.log("n is " + n);
console.log(1 + 2 + "3");
console.log("1" + 2 + 3);
console.log(`Hello ${name}, ${n} + ${n} = ${n + n}`);
console.log("a" + null + undefined + true);
console.log("x" + 1 + 1, 1 + 1 + "x");
```

```checks
outcome : Normal
```

### TC-T06 · Strict equality versus loose equality, using values typed any

```case
id: TC-T06
level: TS1
kind: run
differential: yes
stdout: "true\nfalse\nfalse\ntrue\ntrue false\ntrue false false false\ntrue false true\nfalse false\n"
```

```ts
let a: any = 1;
let b: any = "1";
console.log(a == b);
console.log(a === b);
console.log(a != b);
console.log(a !== b);
let z: any = 0;
let e: any = "";
console.log(z == e, z === e);
let n: any = null;
let u: any = undefined;
console.log(n == u, n === u, n == 0, u == false);
let t: any = true;
console.log(t == 1, t === 1, t == "1");
let nn: any = NaN;
console.log(nn == nn, nn === nn);
```

```checks
steps : 18
```

### TC-T07 · Truthiness in if: the falsy values

```case
id: TC-T07
level: TS1
kind: run
differential: yes
stdout: "0 is falsy\nempty string is falsy\n\"0\" is truthy\nNaN is falsy\nnull is falsy\n-1 is truthy\n5 is truthy\n"
```

```ts
let values: any = 0;
if (values) { console.log("0 is truthy"); } else { console.log("0 is falsy"); }
values = "";
if (values) { console.log("empty string is truthy"); } else { console.log("empty string is falsy"); }
values = "0";
if (values) { console.log("\"0\" is truthy"); } else { console.log("\"0\" is falsy"); }
values = NaN;
if (values) { console.log("NaN is truthy"); } else { console.log("NaN is falsy"); }
values = null;
if (!values) { console.log("null is falsy"); }
values = -1;
if (values) { console.log("-1 is truthy"); }
const t = 5;
if (t) { console.log("5 is truthy"); }
```

```checks
count event=Condition : 7
```

### TC-T08 · Logical operators return one of their operands

```case
id: TC-T08
level: TS1
kind: run
differential: yes
stdout: "fallback\n0\n0\nfallback\ny\ntrue true\n5 true\n5 true\n"
```

```ts
let a: any = 0;
let b: any = "fallback";
console.log(a || b);
console.log(a && b);
console.log(a ?? b);
let c: any = null;
console.log(c ?? b);
let xs: any = "x";
console.log(xs && "y");
console.log(!a, !!b);
let s: number = 0;
let hits: boolean = false || (s = 5) > 3;
console.log(s, hits);
let w: boolean = true || (s = 9) > 3;
console.log(s, w);
```

### TC-T09 · let, const and var: declaration and assignment

```case
id: TC-T09
level: TS1
kind: run
differential: yes
stdout: "5 11 3 4\n"
```

```ts
let a: number = 1;
var b: number = 2;
const c: number = 3;
a = a + c;
b += 10;
a++;
--b;
let d: number;
d = 4;
console.log(a, b, c, d);
```

```checks
var line=10 hit=1 : a=5; b=11; c=3; d=4
var line=6 hit=1 : a=5
```

### TC-T10 · var is hoisted: it exists, undefined, before its line

```case
id: TC-T10
level: TS1
kind: run
differential: yes
stdout: "undefined\n5\n"
```

```ts
console.log(x);
var x: number | undefined = 5;
console.log(x);
```

```checks
var line=1 hit=1 : x=undefined
var line=2 hit=1 : x=5
outcome : Normal
```

### TC-T11 · let before its line is the temporal dead zone: ReferenceError

The compiler cannot see this one: `later` is declared above the use in the text, but its line never ran. Plain use before the declaration is TS2448 (TC-E05).

```case
id: TC-T11
level: TS1
kind: run
differential: yes
stdout: "1\n"
```

```ts
let before: number = 1;
console.log(before);
switch (before) {
  case 0:
    let later: number | undefined = 2;
    break;
  case 1:
    console.log(later);
}
```

```checks
outcome : Uncaught ReferenceError "Cannot access 'later' before initialization"
var line=8 hit=1 : before=1
```

### TC-T12 · Block scope: let inside a block, var leaks out of it

```case
id: TC-T12
level: TS1
kind: run
differential: yes
stdout: "2 3\n1 3\n"
```

```ts
var visible: number = 1;
if (visible > 0) {
  let hidden: number = 2;
  var leaked: number | undefined = 3;
  console.log(hidden, leaked);
}
console.log(visible, leaked);
```

```checks
novar line=7 hit=1 : hidden
var line=7 hit=1 : visible=1; leaked=3
```

### TC-T13 · Shadowing in nested blocks

```case
id: TC-T13
level: TS1
kind: run
differential: yes
stdout: "2\n3\n2\n1\n"
```

```ts
let x: number = 1;
{
  let x: number = 2;
  console.log(x);
  {
    let x: number = 3;
    console.log(x);
  }
  console.log(x);
}
console.log(x);
```

```checks
var line=6 hit=1 : x=3
var line=11 hit=1 : x=1
```

### TC-T14 · while loop and the Condition steps

```case
id: TC-T14
level: TS1
kind: run
differential: yes
stdout: "3\n2\n1\nliftoff\n"
```

```ts
let n: number = 3;
while (n > 0) {
  console.log(n);
  n--;
}
console.log("liftoff");
```

```checks
count event=Condition : 4
loop line=3 hit=1 : 2:1
```

### TC-T15 · for loop with let: each round has its own scope

```case
id: TC-T15
level: TS1
kind: run
differential: yes
stdout: "30\n"
```

```ts
let sum: number = 0;
for (let i: number = 1; i <= 4; i++) {
  sum += i * i;
}
console.log(sum);
```

```checks
var line=3 hit=4 : i=4; sum=30
novar line=5 hit=1 : i
```

### TC-T16 · do-while runs the body once before testing

```case
id: TC-T16
level: TS1
kind: run
differential: yes
stdout: "body 10\n11\n"
```

```ts
let n: number = 10;
do {
  console.log("body", n);
  n++;
} while (n < 3);
console.log(n);
```

```checks
count event=Condition : 1
```

### TC-T17 · break and continue

```case
id: TC-T17
level: TS1
kind: run
differential: yes
stdout: "16\n"
```

```ts
let total: number = 0;
for (let i: number = 0; i < 10; i++) {
  if (i % 2 === 0) {
    continue;
  }
  if (i > 7) {
    break;
  }
  total += i;
}
console.log(total);
```

```checks
count event=Jump : 6
```

### TC-T18 · Labeled break and continue leave an outer loop

```case
id: TC-T18
level: TS1
kind: run
differential: yes
stdout: "0 0\n0 1\n1 0\n1 1\ndone\n"
```

```ts
outer: for (let i: number = 0; i < 3; i++) {
  for (let j: number = 0; j < 3; j++) {
    if (j === 2) {
      continue outer;
    }
    if (i === 2) {
      break outer;
    }
    console.log(i, j);
  }
}
console.log("done");
```

### TC-T19 · switch with break

```case
id: TC-T19
level: TS1
kind: run
differential: yes
stdout: "Wednesday\n"
```

```ts
let day: number = 3;
switch (day) {
  case 1:
    console.log("Monday");
    break;
  case 3:
    console.log("Wednesday");
    break;
  default:
    console.log("Other");
}
```

```checks
count event=Switch : 1
```

### TC-T20 · switch falls through without break, and default in the middle

```case
id: TC-T20
level: TS1
kind: run
differential: yes
stdout: "good\nfair\ndefault\nfalls into D\n"
```

```ts
let grade: string = "B";
switch (grade) {
  case "A":
    console.log("excellent");
  case "B":
    console.log("good");
  case "C":
    console.log("fair");
    break;
  default:
    console.log("unknown");
  case "D":
    console.log("after default");
}
let other: string = "Z";
switch (other) {
  case "A":
    console.log("A");
  default:
    console.log("default");
  case "D":
    console.log("falls into D");
}
```

### TC-T21 · switch compares with strict equality

```case
id: TC-T21
level: TS1
kind: run
differential: yes
stdout: "string one\n"
```

```ts
let v: any = "1";
switch (v) {
  case 1:
    console.log("number one");
    break;
  case "1":
    console.log("string one");
    break;
}
```

### TC-T22 · Number formatting: toFixed and toString(radix)

```case
id: TC-T22
level: TS1
kind: run
differential: yes
stdout: "11111111 ff 73\n0.1 -ff 0.0022002200220022002200220022002201\n1.00 3 1.4 1234.57\n0.00 -2 1e+21 0.0000010\nNaN 42 0 31 1000\n12 255 3.14 NaN\n"
```

```ts
let x: number = 255;
console.log(x.toString(2), x.toString(16), x.toString(36));
console.log((0.5).toString(2), (-255).toString(16), (0.1).toString(3));
console.log((1.005).toFixed(2), (2.5).toFixed(0), (1.45).toFixed(1), (1234.5678).toFixed(2));
console.log((0).toFixed(2), (-1.5).toFixed(0), (1e21).toFixed(2), (0.000001).toFixed(7));
console.log(Number("12px"), Number(" 42 "), Number(""), Number("0x1f"), Number("1e3"));
console.log(parseInt("12px"), parseInt("ff", 16), parseFloat("3.14abc"), parseInt(""));
```

### TC-T23 · String methods

```case
id: TC-T23
level: TS1
kind: run
differential: yes
stdout: "12 HELLO, WORLD hello, world\ne e 101 d\n4 8 -1 true\nWorld Worl lo,  true true\npad| 005 abxyx| ababab\nX-b-a X-b-X abc\nundefined true undefined\n"
```

```ts
const s: string = "Hello, World";
console.log(s.length, s.toUpperCase(), s.toLowerCase());
console.log(s.charAt(1), s[1], s.charCodeAt(1), s.at(-1));
console.log(s.indexOf("o"), s.lastIndexOf("o"), s.indexOf("z"), s.includes("World"));
console.log(s.slice(7), s.slice(-5, -1), s.substring(7, 3), s.startsWith("Hell"), s.endsWith("d"));
console.log("  pad ".trim() + "|", "5".padStart(3, "0"), "ab".padEnd(5, "xy") + "|", "ab".repeat(3));
console.log("a-b-a".replace("a", "X"), "a-b-a".replaceAll("a", "X"), "a".concat("b", "c"));
console.log(s[99], s.charAt(99) === "", s.at(99));
```

### TC-T24 · Unicode: length counts UTF-16 units, for-of counts code points

```case
id: TC-T24
level: TS1
kind: run
differential: yes
stdout: "4\na 1 97\né 1 233\n😀 2 128512\nHi 2\n"
```

```ts
const word: string = "a\u00e9\ud83d\ude00";
console.log(word.length);
for (const ch of word) {
  console.log(ch, ch.length, ch.codePointAt(0));
}
console.log(String.fromCharCode(72, 105), String.fromCodePoint(128512).length);
```

### TC-T25 · console.log formats several arguments and format specifiers

```case
id: TC-T25
level: TS1
kind: run
differential: yes
stdout: "a 1 true null undefined b\nAda is 36.5 years and 36, 1.5\n100% 5\n1 2\n% x\n\"q\"\n\n\nx\ny\n-0 0\n"
```

```ts
console.log("a", 1, true, null, undefined, "b");
console.log("%s is %d years and %i, %f", "Ada", 36.5, 36.9, "1.5");
console.log("100%", 5);
console.log("%s", 1, 2);
console.log("%%", "x");
console.log("%j", "q");
console.log();
console.log("");
console.log("x\ny");
console.log(-0, 0);
```

### TC-T26 · Math functions

```case
id: TC-T26
level: TS1
kind: run
differential: yes
stdout: "5 2 -Infinity Infinity\n3 -2 0 -2 2 -1\n4 4 3 1024 -1 5\n3.141592653589793 2.718281828459045 9007199254740991 2.220446049250313e-16\n3 NaN 0 1\n"
```

```ts
console.log(Math.max(1, 5, 3), Math.min(4, 2), Math.max(), Math.min());
console.log(Math.round(2.5), Math.round(-2.5), Math.round(0.49), Math.floor(-1.5), Math.ceil(1.2), Math.trunc(-1.9));
console.log(Math.abs(-4), Math.sqrt(16), Math.cbrt(27), Math.pow(2, 10), Math.sign(-3), Math.hypot(3, 4));
console.log(Math.PI, Math.E, Number.MAX_SAFE_INTEGER, Number.EPSILON);
console.log(Math.floor(7 / 2), Math.sqrt(-1), Math.log(1), Math.exp(0));
```

### TC-T27 · typeof and the type of each result

```case
id: TC-T27
level: TS1
kind: run
differential: yes
stdout: "number string boolean undefined object number\nstring\nstring\n"
```

```ts
let a: any = 5;
console.log(typeof a, typeof "s", typeof true, typeof undefined, typeof null, typeof NaN);
a = "now a string";
console.log(typeof a);
console.log(typeof typeof 1);
```

### TC-T28 · Increment and decrement: prefix and postfix

```case
id: TC-T28
level: TS1
kind: run
differential: yes
stdout: "5 5 7 7 5\n6 number\n"
```

```ts
let i: number = 5;
let a: number = i++;
let b: number = ++i;
let c: number = i--;
let d: number = --i;
console.log(i, a, b, c, d);
let s: any = "5";
s++;
console.log(s, typeof s);
```

### TC-T29 · Ternary, comma, exponent, bitwise and shifts

```case
id: TC-T29
level: TS1
kind: run
differential: yes
stdout: "odd\n512 4\n1 7 6 -6 -2147483648 -4 15\n8\n0 -2147483648 3\n"
```

```ts
let n: number = 7;
let kind: string = n % 2 === 0 ? "even" : "odd";
console.log(kind);
console.log(2 ** 3 ** 2, (-2) ** 2);
console.log(5 & 3, 5 | 3, 5 ^ 3, ~5, 1 << 31, -8 >> 1, -8 >>> 28);
let x: number = (n++, n);
console.log(x);
console.log(2 ** 32 | 0, 2 ** 31 | 0, 3.7 | 0);
```

### TC-T30 · Compound and logical assignment

```case
id: TC-T30
level: TS1
kind: run
differential: yes
stdout: "3\nset!\n9\n3\n"
```

```ts
let a: number = 10;
a -= 3; a *= 2; a /= 7; a **= 3; a %= 5;
console.log(a);
let x: any = null;
x ??= "set";
x ||= "not used";
x &&= x + "!";
console.log(x);
let y: number = 0;
y ||= 9;
console.log(y);
let z: number = 4;
z <<= 2; z >>= 1; z |= 1; z &= 7; z ^= 2;
console.log(z);
```

### TC-T31 · Uncaught throw ends the run at the throw

```case
id: TC-T31
level: TS1
kind: run
differential: yes
stdout: "before\n"
```

```ts
console.log("before");
let limit: number = 3;
if (limit > 2) {
  throw new Error("limit is too big");
}
console.log("never printed");
```

```checks
outcome : Uncaught Error "limit is too big"
count event=Throw : 1
```

### TC-T32 · Throw of the other Error types

```case
id: TC-T32
level: TS1
kind: run
differential: yes
stdout: ""
```

```ts
let n: number = 5;
if (n > 1) {
  throw new RangeError("n out of range: " + n);
}
```

```checks
outcome : Uncaught RangeError "n out of range: 5"
```

### TC-T33 · Error with no message

```case
id: TC-T33
level: TS1
kind: run
differential: yes
stdout: "start\n"
```

```ts
console.log("start");
throw new TypeError();
```

```checks
outcome : Uncaught TypeError ""
```

### TC-T34 · Infinite loop ends at the step limit

Limits(maxSteps = 1000).

```case
id: TC-T34
level: TS1
kind: run
differential: no
stdout: ""
```

```ts
let i: number = 0;
while (true) {
  i++;
}
```

```checks
outcome : LimitHit STEPS
```

### TC-T35 · Output limit

Limits(maxOutputChars = 300).

```case
id: TC-T35
level: TS1
kind: run
differential: no
stdout: "0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n0123456789012345678901234567890123456789\n"
```

```ts
for (let i: number = 0; i < 100; i++) {
  console.log("0123456789012345678901234567890123456789");
}
```

```checks
outcome : LimitHit OUTPUT
```

### TC-T36 · Long string is cut in the display but not in the output

```case
id: TC-T36
level: TS1
kind: run
differential: yes
stdout: "72\nabcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqrstuvwxyz0123456789\n"
```

```ts
let s: string = "abcdefghijklmnopqrstuvwxyz0123456789abcdefghijklmnopqrstuvwxyz0123456789";
console.log(s.length);
console.log(s);
```

```checks
outcome : Normal
```

### TC-T37 · Condition constant true loop with break

```case
id: TC-T37
level: TS1
kind: run
differential: yes
stdout: "3\n"
```

```ts
let n: number = 0;
while (true) {
  n++;
  if (n >= 3) break;
}
console.log(n);
```

### TC-T38 · for with no parts and var declaration

```case
id: TC-T38
level: TS1
kind: run
differential: yes
stdout: "8 3\n"
```

```ts
var k: number = 0;
for (;;) {
  k += 2;
  if (k > 6) break;
}
for (var m: number = 0; m < 3; m++) {}
console.log(k, m);
```

### TC-T39 · Strings compare by code units, not by number

```case
id: TC-T39
level: TS1
kind: run
differential: yes
stdout: "true true true true\ntrue false\n"
```

```ts
console.log("a" < "b", "B" < "a", "10" < "9", "abc" < "abd");
console.log(2 < 12, "2" < "12");
```

### TC-T40 · Number to string: integers, big and small

```case
id: TC-T40
level: TS1
kind: run
differential: yes
stdout: "100 1000 255 5 15 1000000 0.5 5 1e+21 12345678901234567000\n0.000001 1e-7 123.456 1e+100\n0.30000000000000004 0.7999999999999999 434.99999999999994 3.3000000000000003 9007199254740992\n"
```

```ts
console.log(100, 1e3, 0xff, 0b101, 0o17, 1_000_000, .5, 5., 1e21, 12345678901234567890);
console.log(String(0.000001), String(0.0000001), (123.456).toString(), (1e100).toString());
console.log(0.1 * 3, 0.7 + 0.1, 4.35 * 100, 1.1 + 2.2, 9007199254740993);
```

### TC-T41 · Number() conversions of strings and booleans

```case
id: TC-T41
level: TS1
kind: run
differential: yes
stdout: "3.5 1 0 0 NaN NaN\n12 true null undefined false true false\ntrue false true false\n"
```

```ts
console.log(Number("3.5"), Number(true), Number(false), Number(null), Number(undefined), Number("abc"));
console.log(String(12), String(true), String(null), String(undefined), Boolean(""), Boolean("false"), Boolean(0));
console.log(isNaN(Number("x")), isFinite(1 / 0), Number.isInteger(5.0), Number.isSafeInteger(2 ** 53));
```

### TC-T42 · A sum computed with a loop shown step by step

```case
id: TC-T42
level: TS1
kind: run
differential: yes
stdout: "total 6\n"
```

```ts
let total: number = 0;
for (let i: number = 1; i <= 3; i++) {
  total = total + i;
}
console.log("total", total);
```

```checks
steps : 15
var line=3 hit=3 : total=6; i=3
```
