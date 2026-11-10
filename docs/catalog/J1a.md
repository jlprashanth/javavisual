# Test catalog: J1a: expressions, variables, conditionals, switch

Generated from programs that were compiled and run with JDK 21. Format: `docs/INTERPRETER_SPEC.md` section 9.

### TC-A01 · Operator precedence and left-to-right subtraction

Baseline for step counting: Start, four Declare steps, one Print, End.

```case
id: TC-A01
level: J1a
kind: run
differential: yes
stdout: "14 20 3 9\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int a = 2 + 3 * 4;
        int b = (2 + 3) * 4;
        int c = 10 - 4 - 3;
        int d = 10 - (4 - 3);
        System.out.println(a + " " + b + " " + c + " " + d);
    }
}
```

```checks
steps : 7
var line=3 hit=1 : a=14
var line=5 hit=1 : a=14; b=20; c=3
novar line=3 hit=1 : b
outcome : Normal
```

### TC-A02 · Integer division truncates toward zero; remainder takes the sign of the left operand

```case
id: TC-A02
level: J1a
kind: run
differential: yes
stdout: "3\n-3\n1\n-1\n1\n0\n0\n2\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println(7 / 2);
        System.out.println(-7 / 2);
        System.out.println(7 % 3);
        System.out.println(-7 % 3);
        System.out.println(7 % -3);
        System.out.println(1 / 2);
        System.out.println(2 / 3 * 3);
        System.out.println(2 * 3 / 3);
    }
}
```

```checks
steps : 10
outcome : Normal
```

### TC-A03 · int/int stays int even when stored in a double

One declaration statement with two declarators emits two Declare steps.

```case
id: TC-A03
level: J1a
kind: run
differential: yes
stdout: "3.0 3.5 3.5 3.0 0.0 2.0\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int a = 7, b = 2;
        double p = a / b;
        double q = a / 2.0;
        double r = (double) a / b;
        double s = (double) (a / b);
        double t = 1 / 2 * 4.0;
        double u = 4.0 * 1 / 2;
        System.out.println(p + " " + q + " " + r + " " + s + " " + t + " " + u);
    }
}
```

```checks
count line=3 : 2
var line=3 hit=2 : a=7; b=2
var line=4 hit=1 : p=3.0
var line=7 hit=1 : r=3.5; s=3.0
outcome : Normal
```

### TC-A04 · String concatenation is left to right

```case
id: TC-A04
level: J1a
kind: run
differential: yes
stdout: "a12\n3a\nsum: 3\nx1.0truenull\nn=56\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println("a" + 1 + 2);
        System.out.println(1 + 2 + "a");
        System.out.println("sum: " + (1 + 2));
        System.out.println("x" + 1.0 + true + null);
        String s = "n=";
        s += 5;
        s = s + 2 * 3;
        System.out.println(s);
    }
}
```

```checks
var line=8 hit=1 : s="n=5"
var line=9 hit=1 : s="n=56"
outcome : Normal
```

### TC-A05 · i++ gives the old value, ++i gives the new value

An increment that is not the whole statement gets its own Assign step, before the statement's own step.

```case
id: TC-A05
level: J1a
kind: run
differential: yes
stdout: "5 7 7\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int i = 5;
        int a = i++;
        int b = ++i;
        System.out.println(a + " " + b + " " + i);
    }
}
```

```checks
steps : 8
events line=4 : Assign(i 5->6 ++) | Declare(a=5)
events line=5 : Assign(i 6->7 ++) | Declare(b=7)
var line=4 hit=1 : i=6
novar line=4 hit=1 : a
outcome : Normal
```

### TC-A06 · Several side effects in one expression run strictly left to right

x = 1 + 3. "i = i++" stores the old value back. "k += k++" reads k (2) first, then adds the old value (2).

```case
id: TC-A06
level: J1a
kind: run
differential: yes
stdout: "4 3 4\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int i = 1;
        int x = i++ + ++i;
        i = i++;
        int k = 2;
        k += k++;
        System.out.println(x + " " + i + " " + k);
    }
}
```

```checks
events line=4 : Assign(i 1->2 ++) | Assign(i 2->3 ++) | Declare(x=4)
events line=5 : Assign(i 3->4 ++) | Assign(i 4->3 =)
events line=7 : Assign(k 2->3 ++) | Assign(k 3->4 +=)
outcome : Normal
```

### TC-A07 · Compound assignment casts back to the variable's type

```case
id: TC-A07
level: J1a
kind: run
differential: yes
stdout: "2 d\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int x = 10;
        x += 3.7;
        x *= 2 + 3;
        x /= 2;
        x %= 5;
        char c = 'a';
        c += 2;
        c++;
        System.out.println(x + " " + c);
    }
}
```

```checks
var line=4 hit=1 : x=13
var line=5 hit=1 : x=65
var line=7 hit=1 : x=2
var line=9 hit=1 : c='c'
outcome : Normal
```

### TC-A08 · int overflow wraps around; int * int overflows before it is widened to long

```case
id: TC-A08
level: J1a
kind: run
differential: yes
stdout: "-2147483648 2147483647\n1410065408 10000000000 10000000000\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int max = 2147483647;
        int wrapped = max + 1;
        int min = -2147483648;
        int under = min - 1;
        int a = 100000;
        int b = 100000;
        long wrong = a * b;
        long right = (long) a * b;
        long lit = 100000L * b;
        System.out.println(wrapped + " " + under);
        System.out.println(wrong + " " + right + " " + lit);
    }
}
```

```checks
var line=4 hit=1 : wrapped=-2147483648
var line=9 hit=1 : wrong=1410065408
outcome : Normal
```

### TC-A10 · double arithmetic and how doubles print

```case
id: TC-A10
level: J1a
kind: run
differential: yes
stdout: "0.30000000000000004\n0.3333333333333333\n5.0\n1.0E7\n1234567.0\n1.0E-5\n110.00000000000001\nInfinity\nNaN\n3 -3\nfalse\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println(0.1 + 0.2);
        System.out.println(1.0 / 3);
        System.out.println(10.0 / 2);
        System.out.println(1e7);
        System.out.println(1234567.0);
        System.out.println(0.00001);
        System.out.println(100.0 * 1.1);
        System.out.println(5 / 0.0);
        System.out.println(0.0 / 0.0);
        System.out.println((int) 3.99 + " " + (int) -3.99);
        System.out.println(0.1 + 0.2 == 0.3);
    }
}
```

```checks
outcome : Normal
```

### TC-A11 · && and

Line A must not throw: the division is never evaluated.

```case
id: TC-A11
level: J1a
kind: run
differential: yes
stdout: "false false true false true 2\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int i = 0;
        boolean a = i != 0 && 10 / i > 1;
        boolean b = false && i++ > 0;
        boolean c = true || i++ > 0;
        boolean d = false & i++ > 0;
        boolean e = true | i++ > 0;
        System.out.println(a + " " + b + " " + c + " " + d + " " + e + " " + i);
    }
}
```

```checks
count line=4 : 1
count line=5 : 1
var line=5 hit=1 : i=0; b=false
events line=7 : Assign(i 0->1 ++) | Declare(d=false)
outcome : Normal
```

### TC-A12 · Ternary operator, nested ternary, and numeric promotion of its two branches

A ternary never gets its own step.

```case
id: TC-A12
level: J1a
kind: run
differential: yes
stdout: "odd 7 medium\n1.0\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int n = 7;
        String kind = n % 2 == 0 ? "even" : "odd";
        int abs = n < 0 ? -n : n;
        String size = n < 5 ? "small" : n < 10 ? "medium" : "large";
        System.out.println(kind + " " + abs + " " + size);
        System.out.println(true ? 1 : 2.0);
    }
}
```

```checks
steps : 8
var line=6 hit=1 : size="medium"
outcome : Normal
```

### TC-A13 · char is a small number: arithmetic, casts, concatenation

```case
id: TC-A13
level: J1a
kind: run
differential: yes
stdout: "98 b b 7\n195\nab\nz\n98z\nza1\n"
```

```java
public class Main {
    public static void main(String[] args) {
        char c = 'a';
        int code = c + 1;
        char next = (char) (c + 1);
        c++;
        int digit = '7' - '0';
        System.out.println(code + " " + next + " " + c + " " + digit);
        System.out.println('a' + 'b');
        System.out.println("" + 'a' + 'b');
        System.out.println((char) ('a' + 25));
        System.out.println('a' + 1 + "z");
        System.out.println("z" + 'a' + 1);
    }
}
```

```checks
var line=4 hit=1 : code=98
var line=5 hit=1 : next='b'
outcome : Normal
```

### TC-A14 · Boolean operators and their precedence

```case
id: TC-A14
level: J1a
kind: run
differential: yes
stdout: "true\nfalse\ntrue\nfalse\ntrue\ntrue\n"
```

```java
public class Main {
    public static void main(String[] args) {
        boolean t = true;
        boolean f = false;
        System.out.println(t || f && f);
        System.out.println((t || f) && f);
        System.out.println(!t == f);
        System.out.println(t ^ t);
        System.out.println(5 > 3 == true);
        System.out.println(!(5 > 3) || 2 <= 2);
    }
}
```

```checks
outcome : Normal
```

### TC-A17 · Operands are evaluated left to right, even when a later operand changes a variable

r = 1 + 5 * 5. s = 2 * 3. t = 2 * 2.

```case
id: TC-A17
level: J1a
kind: run
differential: yes
stdout: "26 6 4 5 3 3\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int i = 1;
        int r = i + (i = 5) * i;
        int j = 2;
        int s = j++ * j;
        int k = 2;
        int t = k * k++;
        System.out.println(r + " " + s + " " + t + " " + i + " " + j + " " + k);
    }
}
```

```checks
events line=4 : Assign(i 1->5 =) | Declare(r=26)
events line=6 : Assign(j 2->3 ++) | Declare(s=6)
events line=8 : Assign(k 2->3 ++) | Declare(t=4)
outcome : Normal
```

### TC-A19 · Bitwise and shift operators

```case
id: TC-A19
level: J1a
kind: run
differential: yes
stdout: "1\n7\n6\n-6\n8\n-4\n15\n1099511627776\n"
```

```java
public class Main {
    public static void main(String[] args) {
        System.out.println(5 & 3);
        System.out.println(5 | 3);
        System.out.println(5 ^ 3);
        System.out.println(~5);
        System.out.println(1 << 3);
        System.out.println(-16 >> 2);
        System.out.println(-16 >>> 28);
        System.out.println(1L << 40);
    }
}
```

```checks
outcome : Normal
```

### TC-B01 · if / else-if picks the first true branch only

```case
id: TC-B01
level: J1a
kind: run
differential: yes
stdout: "pass\nB\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int marks = 75;
        if (marks >= 50) {
            System.out.println("pass");
        } else if (marks >= 70) {
            System.out.println("good");
        } else {
            System.out.println("fail");
        }
        if (marks >= 90) {
            System.out.println("A");
        } else if (marks >= 70) {
            System.out.println("B");
        } else {
            System.out.println("C");
        }
    }
}
```

```checks
steps : 8
events line=4 : Condition(true)
events line=11 : Condition(false)
events line=13 : Condition(true)
outcome : Normal
```

### TC-B02 · A dangling else belongs to the nearest if

```case
id: TC-B02
level: J1a
kind: run
differential: yes
stdout: "first done\nelse of inner\nsecond done\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int a = 5;
        int b = -1;
        if (a > 10)
            if (b > 0)
                System.out.println("both");
        else
            System.out.println("else of inner");
        System.out.println("first done");
        int c = 20;
        if (c > 10)
            if (b > 0)
                System.out.println("both");
        else
            System.out.println("else of inner");
        System.out.println("second done");
    }
}
```

```checks
events line=5 : Condition(false)
events line=13 : Condition(false)
outcome : Normal
```

### TC-B03 · Without braces an if controls one statement only

```case
id: TC-B03
level: J1a
kind: run
differential: yes
stdout: "always\nend\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int x = 1;
        if (x > 5)
            System.out.println("big");
            System.out.println("always");
        System.out.println("end");
    }
}
```

```checks
steps : 6
events line=4 : Condition(false)
outcome : Normal
```

### TC-B04 · switch falls through until break; default can sit in the middle

```case
id: TC-B04
level: J1a
kind: run
differential: yes
stdout: "two\nthree\ndefault\nc4\nend\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int day = 2;
        switch (day) {
            case 1:
                System.out.println("one");
            case 2:
                System.out.println("two");
            case 3:
                System.out.println("three");
                break;
            default:
                System.out.println("other");
        }
        int code = 9;
        switch (code) {
            case 1:
                System.out.println("c1");
                break;
            default:
                System.out.println("default");
            case 4:
                System.out.println("c4");
        }
        System.out.println("end");
    }
}
```

```checks
events line=4 : Switch(case 2)
events line=11 : Jump(break)
events line=16 : Switch(default)
outcome : Normal
```

### TC-B05 · switch on String and char, grouped labels, no match

```case
id: TC-B05
level: J1a
kind: run
differential: yes
stdout: "stopping\ngood\nend\n"
```

```java
public class Main {
    public static void main(String[] args) {
        String cmd = "halt";
        switch (cmd) {
            case "go":
                System.out.println("going");
                break;
            case "stop":
            case "halt":
                System.out.println("stopping");
                break;
            default:
                System.out.println("unknown");
        }
        char grade = 'B';
        switch (grade) {
            case 'A':
                System.out.println("top");
                break;
            case 'B':
                System.out.println("good");
                break;
        }
        int n = 7;
        switch (n) {
            case 1:
                System.out.println("one");
                break;
        }
        System.out.println("end");
    }
}
```

```checks
events line=25 : Switch(none)
outcome : Normal
```

### TC-B06 · Block scope: a name can be reused once the first block has ended

```case
id: TC-B06
level: J1a
kind: run
differential: yes
stdout: "24\n12\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int total = 0;
        {
            int x = 5;
            total += x;
        }
        {
            int x = 7;
            total += x;
        }
        if (total > 0) {
            int y = total * 2;
            System.out.println(y);
        }
        System.out.println(total);
    }
}
```

```checks
var line=6 hit=1 : x=5; total=5
var line=10 hit=1 : x=7; total=12
novar line=16 hit=1 : x
novar line=16 hit=1 : y
outcome : Normal
```

### TC-X00 · Uncaught division by zero stops the program; earlier output stays

After Throw, one Unwind step per abandoned frame. The trace ends there, with no End step.

```case
id: TC-X00
level: J1a
kind: run
differential: yes
stdout: "before\n"
```

```java
public class Main {
    public static void main(String[] args) {
        int a = 5;
        int b = 0;
        System.out.println("before");
        System.out.println(a / b);
        System.out.println("after");
    }
}
```

```checks
steps : 6
events line=6 : Throw(ArithmeticException) | Unwind(main)
outcome : Uncaught ArithmeticException "/ by zero"
```

### TC-E01 · Missing semicolon

```case
id: TC-E01
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int x = 5
        System.out.println(x);
    }
}
```

```checks
diag : SYNTAX S001 line=3
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: ';' expected

### TC-E02 · Missing closing brace

```case
id: TC-E02
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int x = 5;
        if (x > 3) {
            System.out.println(x);
    }
}
```

```checks
diag : SYNTAX S002
```

javac reports (for reference only; the app shows its own plain-English message):

- line 7: reached end of file while parsing

### TC-E03 · Unclosed string literal and bad char literal

```case
id: TC-E03
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        String s = "abc;
    }
}
```

```checks
diag : SYNTAX S004 line=3
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: unclosed string literal

### TC-E04 · A char literal holds exactly one character

```case
id: TC-E04
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        char c = 'ab';
    }
}
```

```checks
diag : SYNTAX S005 line=3
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: unclosed character literal
- line 3: unclosed character literal
- line 3: not a statement

### TC-E05 · if needs parentheses around its condition

```case
id: TC-E05
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int x = 7;
        if x > 5 {
            System.out.println(x);
        }
    }
}
```

```checks
diag : SYNTAX S003 line=4
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: '(' expected
- line 4: ')' expected

### TC-E06 · Using a name that was never declared (typo)

```case
id: TC-E06
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int total = 5;
        System.out.println(totl);
    }
}
```

```checks
diag : COMPILE E001 line=4
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: cannot find symbol

### TC-E07 · A variable declared inside a block does not exist after it

```case
id: TC-E07
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int n = 3;
        if (n > 0) {
            int inner = 1;
        }
        System.out.println(inner);
    }
}
```

```checks
diag : COMPILE E001 line=7
```

javac reports (for reference only; the app shows its own plain-English message):

- line 7: cannot find symbol

### TC-E09 · Lossy conversions need an explicit cast

```case
id: TC-E09
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        double d = 3.7;
        int n = d;
        long big = 5;
        int small = big;
        int x = 5.0;
    }
}
```

```checks
diag : COMPILE E002 line=4
diag : COMPILE E002 line=6
diag : COMPILE E002 line=7
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: incompatible types: possible lossy conversion from double to int
- line 6: incompatible types: possible lossy conversion from long to int
- line 7: incompatible types: possible lossy conversion from double to int

### TC-E10 · Unrelated types cannot be assigned

```case
id: TC-E10
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int n = "5";
        boolean ok = 1;
        String s = 5;
    }
}
```

```checks
diag : COMPILE E003 line=3
diag : COMPILE E003 line=4
diag : COMPILE E003 line=5
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: incompatible types: String cannot be converted to int
- line 4: incompatible types: int cannot be converted to boolean
- line 5: incompatible types: int cannot be converted to String

### TC-E12 · Reading a local before it definitely has a value

```case
id: TC-E12
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int x;
        System.out.println(x);
        int n = 3;
        int y;
        if (n > 2) {
            y = 1;
        }
        System.out.println(y);
    }
}
```

```checks
diag : COMPILE E005 line=4
diag : COMPILE E005 line=10
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: variable x might not have been initialized
- line 10: variable y might not have been initialized

### TC-E19 · A final variable cannot be assigned again

```case
id: TC-E19
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        final int LIMIT = 10;
        LIMIT = 11;
    }
}
```

```checks
diag : COMPILE E013 line=4
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: cannot assign a value to final variable LIMIT

### TC-E20 · Operators need operands of the right kind

```case
id: TC-E20
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        boolean b = true;
        int n = b + 1;
        String s = "a" - 1;
        boolean m = !5;
    }
}
```

```checks
diag : COMPILE E014 line=4
diag : COMPILE E014 line=5
diag : COMPILE E014 line=6
```

javac reports (for reference only; the app shows its own plain-English message):

- line 4: bad operand types for binary operator '+'
- line 5: bad operand types for binary operator '-'
- line 6: bad operand type int for unary operator '!'

### TC-E23 · Duplicate case label

```case
id: TC-E23
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        int d = 1;
        switch (d) {
            case 1:
                System.out.println("a");
                break;
            case 1:
                System.out.println("b");
                break;
        }
    }
}
```

```checks
diag : COMPILE E017 line=8
```

javac reports (for reference only; the app shows its own plain-English message):

- line 8: duplicate case label

### TC-E25 · Unknown type name

```case
id: TC-E25
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        Strng s = "a";
    }
}
```

```checks
diag : COMPILE E026 line=3
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: cannot find symbol

### TC-E30 · Integer literal too large for int (needs an L suffix)

```case
id: TC-E30
level: J1a
kind: compile-error
```

```java
public class Main {
    public static void main(String[] args) {
        long big = 3000000000;
    }
}
```

```checks
diag : COMPILE E028 line=3
```

javac reports (for reference only; the app shows its own plain-English message):

- line 3: integer number too large
